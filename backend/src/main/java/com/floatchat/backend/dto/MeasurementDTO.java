package com.floatchat.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasurementDTO {
    private String wmoId;
    private LocalDate profileDate;
    private Double latitude;
    private Double longitude;
    private Double depthM;
    private Double pressureDbar;
    private Double temperatureC;
    private Double salinityPsu;
}
