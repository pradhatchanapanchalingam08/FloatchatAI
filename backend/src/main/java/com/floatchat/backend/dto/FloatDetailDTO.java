package com.floatchat.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Returned when a user clicks a float marker: metadata, latest profile by depth, and its history. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FloatDetailDTO {
    private FloatDTO floatInfo;
    private List<MeasurementDTO> recentMeasurements;
    private List<AnalyticsDto.MonthlyPoint> history;
}
