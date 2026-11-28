package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto.DepthPoint;
import com.floatchat.backend.dto.AnalyticsDto.MonthlyPoint;
import com.floatchat.backend.dto.AnalyticsDto.Summary;
import org.springframework.stereotype.Component;

import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/**
 * Deterministic, explainable "AI insights" for the Explorer and PDF reports: year-over-year change,
 * seasonal extremes, the steepest thermal gradient, and variability. Pure functions over aggregates,
 * so every sentence can be traced back to numbers on screen.
 */
@Component
public class InsightGenerator {

    public List<String> generate(Summary summary, List<MonthlyPoint> monthly, List<DepthPoint> depth) {
        List<String> out = new ArrayList<>();
        if (summary == null || summary.measurementCount() == 0 || monthly.isEmpty()) {
            out.add("No measurements match the selected filters. Widen the date range or pick another region.");
            return out;
        }

        // 1) Change over time: latest 12 months vs the 12 before, else first half vs second half.
        int n = monthly.size();
        List<MonthlyPoint> recent;
        List<MonthlyPoint> earlier;
        String basis;
        if (n >= 13) {
            int split = Math.max(0, n - 12);
            recent = monthly.subList(split, n);
            earlier = monthly.subList(Math.max(0, split - 12), split);
            basis = "the previous 12 months";
        } else if (n >= 4) {
            recent = monthly.subList(n / 2, n);
            earlier = monthly.subList(0, n / 2);
            basis = "the first half of the selected period";
        } else {
            recent = List.of();
            earlier = List.of();
            basis = "";
        }
        if (!recent.isEmpty() && !earlier.isEmpty()) {
            double dt = avg(recent, true) - avg(earlier, true);
            out.add(String.format(Locale.ROOT, "Average temperature %s by %.1f°C compared to %s (%.1f°C → %.1f°C).",
                    dt >= 0 ? "increased" : "decreased", Math.abs(dt), basis, avg(earlier, true), avg(recent, true)));
            double ds = avg(recent, false) - avg(earlier, false);
            if (Math.abs(ds) >= 0.1) {
                out.add(String.format(Locale.ROOT, "Average salinity %s by %.2f PSU over the same comparison.",
                        ds >= 0 ? "rose" : "fell", Math.abs(ds)));
            }
        }

        // 2) Seasonal extremes across calendar months.
        TreeMap<Integer, double[]> byMonth = new TreeMap<>();
        for (MonthlyPoint p : monthly) {
            int m = Integer.parseInt(p.label().substring(5, 7));
            double[] acc = byMonth.computeIfAbsent(m, k -> new double[2]);
            acc[0] += p.temperature();
            acc[1] += 1;
        }
        if (byMonth.size() >= 6) {
            int warm = -1, cool = -1;
            double wv = -1e9, cv = 1e9;
            for (var e : byMonth.entrySet()) {
                double v = e.getValue()[0] / e.getValue()[1];
                if (v > wv) { wv = v; warm = e.getKey(); }
                if (v < cv) { cv = v; cool = e.getKey(); }
            }
            out.add(String.format(Locale.ROOT, "Seasonally, %s is the warmest month (%.1f°C) and %s the coolest (%.1f°C).",
                    Month.of(warm).getDisplayName(TextStyle.FULL, Locale.ENGLISH), wv,
                    Month.of(cool).getDisplayName(TextStyle.FULL, Locale.ENGLISH), cv));
        }

        // 3) Steepest thermal gradient (thermocline indicator).
        if (depth != null && depth.size() >= 3) {
            double worst = 0;
            int idx = -1;
            for (int i = 1; i < depth.size(); i++) {
                double dz = depth.get(i).depth() - depth.get(i - 1).depth();
                if (dz <= 0) continue;
                double grad = (depth.get(i).temperature() - depth.get(i - 1).temperature()) / dz;
                if (grad < worst) { worst = grad; idx = i; }
            }
            if (idx > 0) {
                out.add(String.format(Locale.ROOT, "The steepest cooling occurs between %.0f m and %.0f m (%.2f°C per 100 m), marking the thermocline.",
                        depth.get(idx - 1).depth(), depth.get(idx).depth(), Math.abs(worst) * 100));
            }
        }

        // 4) Variability.
        double sd = stdDev(monthly);
        if (sd > 1.5) {
            out.add(String.format(Locale.ROOT, "Monthly temperature varies widely (σ = %.1f°C), which may reflect strong seasonality, eddies or sensor drift.", sd));
        } else {
            out.add(String.format(Locale.ROOT, "Monthly temperature is relatively stable (σ = %.1f°C) across the selection.", sd));
        }
        return out;
    }

    private static double avg(List<MonthlyPoint> pts, boolean temperature) {
        return pts.stream().mapToDouble(p -> temperature ? p.temperature() : p.salinity()).average().orElse(0);
    }

    private static double stdDev(List<MonthlyPoint> pts) {
        double mean = avg(pts, true);
        double var = pts.stream().mapToDouble(p -> Math.pow(p.temperature() - mean, 2)).average().orElse(0);
        return Math.sqrt(var);
    }
}
