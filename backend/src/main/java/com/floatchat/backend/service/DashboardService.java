package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto.Filter;
import com.floatchat.backend.dto.AnalyticsDto.MonthlyPoint;
import com.floatchat.backend.dto.AnalyticsDto.Summary;
import com.floatchat.backend.dto.DashboardStatsDTO;
import com.floatchat.backend.dto.MonthlyTrendDTO;
import com.floatchat.backend.dto.RecentQueryDTO;
import com.floatchat.backend.model.ArgoFloat;
import com.floatchat.backend.repository.AnalyticsRepository;
import com.floatchat.backend.repository.ArgoFloatRepository;
import com.floatchat.backend.repository.QueryLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Dashboard KPIs. The "last 12 months" window is anchored to the newest profile in the database
 * (not to today's date), so the dashboard is meaningful for any dataset - including historical ones.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ArgoFloatRepository floatRepository;
    private final QueryLogRepository queryLogRepository;
    private final AnalyticsRepository analytics;

    public DashboardStatsDTO getStats() {
        Summary all = analytics.summary(new Filter(null, null, null, null, null, null, null));
        LocalDate anchor = analytics.latestProfileDate();

        List<MonthlyPoint> last12 = anchor == null ? List.of()
                : analytics.monthly(new Filter(null, null, null, anchor.minusMonths(11).withDayOfMonth(1), anchor, null, null));

        var recent = queryLogRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(q -> RecentQueryDTO.builder().queryText(q.getQueryText())
                        .detectedIntent(q.getDetectedIntent()).createdAt(q.getCreatedAt()).build())
                .toList();

        return DashboardStatsDTO.builder()
                .dataThrough(anchor)
                .totalMeasurements(all.measurementCount())
                .totalFloats(floatRepository.count())
                .activeFloats(floatRepository.countByStatus(ArgoFloat.FloatStatus.ACTIVE))
                .oceanRegions(floatRepository.countDistinctRegions())
                .avgTemperature(r2(all.avgTemperature()))
                .avgSalinity(r2(all.avgSalinity()))
                .recentQueries(recent)
                .floatsByRegion(analytics.floatsByRegion())
                .monthlyTemperatureTrend(last12.stream().map(p -> new MonthlyTrendDTO(p.label(), p.temperature())).toList())
                .monthlySalinityTrend(last12.stream().map(p -> new MonthlyTrendDTO(p.label(), p.salinity())).toList())
                .build();
    }

    private static double r2(Double v) { return v == null ? 0.0 : Math.round(v * 100.0) / 100.0; }
}
