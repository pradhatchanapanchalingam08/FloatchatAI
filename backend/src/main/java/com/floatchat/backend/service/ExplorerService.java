package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto.*;
import com.floatchat.backend.repository.AnalyticsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Powers the Explorer page: one call returns every visualization for the active filters. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExplorerService {

    private final AnalyticsRepository analytics;
    private final InsightGenerator insights;

    public Explore explore(Filter raw) {
        Filter f = normalize(raw);
        Summary summary = analytics.summary(f);
        var monthly = analytics.monthly(f);
        var depth = analytics.depthProfile(f);
        return new Explore(summary, monthly, depth, analytics.heatmap(f), analytics.tsScatter(f, 1500),
                analytics.latestFloatPoints(f), insights.generate(summary, monthly, depth));
    }

    public FilterOptions options() {
        return analytics.filterOptions();
    }

    public static Filter normalize(Filter f) {
        if (f == null) return new Filter(null, null, null, null, null, null, null);
        return new Filter(blank(f.region()), blank(f.ocean()), blank(f.floatId()), f.from(), f.to(), f.minDepth(), f.maxDepth());
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
