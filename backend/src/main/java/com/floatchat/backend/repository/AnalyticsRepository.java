package com.floatchat.backend.repository;

import com.floatchat.backend.dto.AnalyticsDto.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregation queries over measurements. Queries are assembled dynamically and ONLY bind the
 * parameters that are present - avoiding the "(:p IS NULL OR ...)" pattern, which PostgreSQL
 * rejects for untyped null parameters.
 *
 * Aggregation happens in the database (GROUP BY), so cost scales with the number of groups
 * rather than the number of raw measurements.
 */
@Repository
public class AnalyticsRepository {

    private static final String FROM =
            " FROM Measurement m JOIN m.profile p JOIN p.argoFloat f LEFT JOIN f.region r ";
    private static final int MAX_ROWS = 20_000;

    @PersistenceContext
    private EntityManager em;

    // ------------------------------------------------------------------ helpers

    private record Where(String clause, Map<String, Object> params) {}

    private Where where(Filter flt) {
        StringBuilder sb = new StringBuilder(" WHERE 1=1");
        Map<String, Object> params = new HashMap<>();
        if (flt == null) return new Where(sb.toString(), params);
        if (notBlank(flt.region())) { sb.append(" AND r.name = :region"); params.put("region", flt.region()); }
        if (notBlank(flt.ocean())) { sb.append(" AND r.oceanBasin = :ocean"); params.put("ocean", flt.ocean()); }
        if (notBlank(flt.floatId())) { sb.append(" AND f.wmoId = :wmo"); params.put("wmo", flt.floatId()); }
        if (flt.from() != null) { sb.append(" AND p.profileDate >= :from"); params.put("from", flt.from()); }
        if (flt.to() != null) { sb.append(" AND p.profileDate <= :to"); params.put("to", flt.to()); }
        if (flt.minDepth() != null) { sb.append(" AND m.depthM >= :minDepth"); params.put("minDepth", flt.minDepth()); }
        if (flt.maxDepth() != null) { sb.append(" AND m.depthM <= :maxDepth"); params.put("maxDepth", flt.maxDepth()); }
        return new Where(sb.toString(), params);
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }

    @SuppressWarnings("unchecked")
    private List<Object[]> run(String select, String groupOrder, Filter flt, int limit) {
        Where w = where(flt);
        Query q = em.createQuery(select + FROM + w.clause() + groupOrder);
        w.params().forEach(q::setParameter);
        q.setMaxResults(limit);
        return q.getResultList();
    }

    private static double d(Object o) { return o == null ? 0.0 : ((Number) o).doubleValue(); }

    private static String ym(Object year, Object month) {
        return String.format("%04d-%02d", ((Number) year).intValue(), ((Number) month).intValue());
    }

    // ------------------------------------------------------------------ queries

    public Summary summary(Filter flt) {
        List<Object[]> rows = run(
                "SELECT count(m), count(distinct f.id), avg(m.temperatureC), avg(m.salinityPsu), "
                        + "min(m.temperatureC), max(m.temperatureC), avg(m.pressureDbar), min(p.profileDate), max(p.profileDate)",
                "", flt, 1);
        Object[] r = rows.get(0);
        return new Summary(((Number) r[0]).longValue(), ((Number) r[1]).longValue(),
                (Double) r[2], (Double) r[3], (Double) r[4], (Double) r[5], (Double) r[6],
                (LocalDate) r[7], (LocalDate) r[8]);
    }

    public List<MonthlyPoint> monthly(Filter flt) {
        List<MonthlyPoint> out = new ArrayList<>();
        for (Object[] r : run(
                "SELECT extract(year from p.profileDate), extract(month from p.profileDate), "
                        + "avg(m.temperatureC), avg(m.salinityPsu), avg(m.pressureDbar), count(m)",
                " GROUP BY extract(year from p.profileDate), extract(month from p.profileDate)"
                        + " ORDER BY extract(year from p.profileDate), extract(month from p.profileDate)",
                flt, MAX_ROWS)) {
            out.add(new MonthlyPoint(ym(r[0], r[1]), round(d(r[2])), round(d(r[3])), round(d(r[4])), ((Number) r[5]).longValue()));
        }
        return out;
    }

    public List<DepthPoint> depthProfile(Filter flt) {
        List<DepthPoint> out = new ArrayList<>();
        for (Object[] r : run(
                "SELECT m.depthM, avg(m.temperatureC), avg(m.salinityPsu), avg(m.pressureDbar)",
                " GROUP BY m.depthM ORDER BY m.depthM", flt, MAX_ROWS)) {
            out.add(new DepthPoint(d(r[0]), round(d(r[1])), round(d(r[2])), round(d(r[3]))));
        }
        return out;
    }

    public List<HeatCell> heatmap(Filter flt) {
        List<HeatCell> out = new ArrayList<>();
        for (Object[] r : run(
                "SELECT extract(year from p.profileDate), extract(month from p.profileDate), m.depthM, "
                        + "avg(m.temperatureC), avg(m.salinityPsu)",
                " GROUP BY extract(year from p.profileDate), extract(month from p.profileDate), m.depthM"
                        + " ORDER BY extract(year from p.profileDate), extract(month from p.profileDate), m.depthM",
                flt, 5_000)) {
            out.add(new HeatCell(ym(r[0], r[1]), d(r[2]), round(d(r[3])), round(d(r[4]))));
        }
        return out;
    }

    /** Raw temperature/salinity pairs for a T-S diagram (capped so the payload stays small). */
    public List<TsPoint> tsScatter(Filter flt, int limit) {
        List<TsPoint> out = new ArrayList<>();
        for (Object[] r : run("SELECT m.temperatureC, m.salinityPsu, m.depthM", " ORDER BY p.profileDate DESC", flt, limit)) {
            out.add(new TsPoint(d(r[0]), d(r[1]), d(r[2])));
        }
        return out;
    }

    /** One point per float: the most recent profile inside the filter, with depth-averaged values. */
    public List<FloatPoint> latestFloatPoints(Filter flt) {
        Map<String, FloatPoint> latest = new LinkedHashMap<>();
        for (Object[] r : run(
                "SELECT f.wmoId, r.name, p.latitude, p.longitude, p.profileDate, avg(m.temperatureC), avg(m.salinityPsu), f.status",
                " GROUP BY f.wmoId, r.name, p.id, p.latitude, p.longitude, p.profileDate, f.status ORDER BY p.profileDate DESC",
                flt, MAX_ROWS)) {
            latest.putIfAbsent((String) r[0], new FloatPoint((String) r[0], r[1] == null ? "Unassigned" : (String) r[1],
                    d(r[2]), d(r[3]), (LocalDate) r[4], round(d(r[5])), round(d(r[6])), String.valueOf(r[7])));
        }
        return new ArrayList<>(latest.values());
    }

    // ------------------------------------------------------------------ reference data

    public LocalDate latestProfileDate() {
        return em.createQuery("SELECT max(p.profileDate) FROM ArgoProfile p", LocalDate.class).getSingleResult();
    }

    public FilterOptions filterOptions() {
        List<String> regions = em.createQuery("SELECT r.name FROM OceanRegion r ORDER BY r.name", String.class).getResultList();
        List<String> oceans = em.createQuery("SELECT DISTINCT r.oceanBasin FROM OceanRegion r ORDER BY r.oceanBasin", String.class).getResultList();
        List<String> floats = em.createQuery("SELECT f.wmoId FROM ArgoFloat f ORDER BY f.wmoId", String.class).getResultList();
        LocalDate min = em.createQuery("SELECT min(p.profileDate) FROM ArgoProfile p", LocalDate.class).getSingleResult();
        LocalDate max = latestProfileDate();
        Double depth = em.createQuery("SELECT max(m.depthM) FROM Measurement m", Double.class).getSingleResult();
        return new FilterOptions(regions, oceans, floats, min, max, depth == null ? 0 : depth);
    }

    public Map<String, Long> floatsByRegion() {
        Map<String, Long> out = new LinkedHashMap<>();
        em.createQuery("SELECT r.name, count(f) FROM ArgoFloat f LEFT JOIN f.region r GROUP BY r.name ORDER BY count(f) DESC", Object[].class)
                .getResultList().forEach(r -> out.put(r[0] == null ? "Unassigned" : (String) r[0], ((Number) r[1]).longValue()));
        return out;
    }

    private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
}
