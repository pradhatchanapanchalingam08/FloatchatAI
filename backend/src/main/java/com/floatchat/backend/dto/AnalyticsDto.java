package com.floatchat.backend.dto;

import java.time.LocalDate;
import java.util.List;

/** Immutable response/filter shapes for the Explorer (filters + visualizations) and reports. */
public final class AnalyticsDto {

    private AnalyticsDto() {}

    /** Every field is optional; null means "no restriction". */
    public record Filter(String region, String ocean, String floatId, LocalDate from, LocalDate to,
                         Double minDepth, Double maxDepth) {}

    public record Summary(long measurementCount, long floatCount, Double avgTemperature, Double avgSalinity,
                          Double minTemperature, Double maxTemperature, Double avgPressure,
                          LocalDate firstDate, LocalDate lastDate) {}

    /** One calendar month of averages. label is yyyy-MM. */
    public record MonthlyPoint(String label, double temperature, double salinity, double pressure, long samples) {}

    public record DepthPoint(double depth, double temperature, double salinity, double pressure) {}

    public record HeatCell(String month, double depth, double temperature, double salinity) {}

    public record TsPoint(double temperature, double salinity, double depth) {}

    public record FloatPoint(String wmoId, String region, double lat, double lon, LocalDate date,
                             double temperature, double salinity, String status) {}

    public record Explore(Summary summary, List<MonthlyPoint> monthly, List<DepthPoint> depthProfile,
                          List<HeatCell> heatmap, List<TsPoint> tsScatter, List<FloatPoint> floats,
                          List<String> insights) {}

    public record FilterOptions(List<String> regions, List<String> oceans, List<String> floatIds,
                                LocalDate minDate, LocalDate maxDate, double maxDepth) {}
}
