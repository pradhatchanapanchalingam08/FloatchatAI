package com.floatchat.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FloatDTO {
    private Long id;
    private String wmoId;
    private String regionName;
    private String status;
    private LocalDate deployDate;
    private Double lastLat;
    private Double lastLon;
    private LocalDateTime lastReportAt;
    private String projectName;
}
