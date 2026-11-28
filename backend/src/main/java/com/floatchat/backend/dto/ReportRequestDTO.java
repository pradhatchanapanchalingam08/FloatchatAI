package com.floatchat.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ReportRequestDTO {
    @NotBlank @Size(max = 160)
    private String title;
    private String regionName;
    private String ocean;
    private String floatId;
    private LocalDate fromDate;
    private LocalDate toDate;
    private Double minDepth;
    private Double maxDepth;
}
