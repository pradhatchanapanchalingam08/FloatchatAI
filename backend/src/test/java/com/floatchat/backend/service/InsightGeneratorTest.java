package com.floatchat.backend.service;

import com.floatchat.backend.dto.AnalyticsDto.DepthPoint;
import com.floatchat.backend.dto.AnalyticsDto.MonthlyPoint;
import com.floatchat.backend.dto.AnalyticsDto.Summary;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InsightGeneratorTest {

    private final InsightGenerator gen = new InsightGenerator();

    private static Summary summary(long n) {
        return new Summary(n, 3, 28.0, 34.0, 20.0, 30.0, 100.0, LocalDate.of(2023, 1, 1), LocalDate.of(2025, 12, 1));
    }

    private static List<MonthlyPoint> series(int months, double start, double step) {
        List<MonthlyPoint> out = new ArrayList<>();
        for (int i = 0; i < months; i++) {
            int y = 2023 + i / 12, m = i % 12 + 1;
            out.add(new MonthlyPoint(String.format("%04d-%02d", y, m), start + step * i, 34.0, 100, 10));
        }
        return out;
    }

    @Test
    void reportsWarmingAgainstPrevious12Months() {
        // 24 months; second year is 1.2C warmer than the first (step 0.1/month => 12 * 0.1 = 1.2)
        List<String> out = gen.generate(summary(100), series(24, 27.0, 0.1), List.of());
        assertThat(out.get(0)).contains("increased by 1.2°C").contains("previous 12 months");
    }

    @Test
    void reportsCoolingWhenSeriesFalls() {
        List<String> out = gen.generate(summary(100), series(24, 30.0, -0.1), List.of());
        assertThat(out.get(0)).contains("decreased by 1.2°C");
    }

    @Test
    void handlesEmptySelectionGracefully() {
        List<String> out = gen.generate(summary(0), List.of(), List.of());
        assertThat(out).hasSize(1);
        assertThat(out.get(0)).contains("No measurements match");
    }

    @Test
    void identifiesThermoclineBetweenDepthLevels() {
        List<DepthPoint> depth = List.of(
                new DepthPoint(0, 29, 34, 0), new DepthPoint(50, 28, 34, 51), new DepthPoint(100, 24, 34, 102),
                new DepthPoint(200, 15, 34, 204), new DepthPoint(500, 8, 34, 510));
        List<String> out = gen.generate(summary(50), series(8, 27, 0.05), depth);
        assertThat(String.join(" ", out)).contains("steepest cooling occurs between 100 m and 200 m");
    }
}
