package com.floatchat.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsDTO {
    private LocalDate dataThrough;
    private long totalMeasurements;
    private long totalFloats;
    private long activeFloats;
    private long oceanRegions;
    private double avgTemperature;
    private double avgSalinity;
    private List<RecentQueryDTO> recentQueries;
    private Map<String, Long> floatsByRegion;
    private List<MonthlyTrendDTO> monthlyTemperatureTrend;
    private List<MonthlyTrendDTO> monthlySalinityTrend;
}
