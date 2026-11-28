package com.floatchat.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedDashboardDTO {
    private Long id;
    @NotBlank @Size(max = 120)
    private String name;
    @NotBlank @Size(max = 4000)
    private String configJson;
}
