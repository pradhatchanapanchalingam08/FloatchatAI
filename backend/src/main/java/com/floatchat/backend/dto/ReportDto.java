package com.floatchat.backend.dto;

import java.time.LocalDateTime;

/** Report metadata for the UI. The server file path is deliberately NOT exposed. */
public record ReportDto(Long id, String title, String filtersJson, LocalDateTime createdAt) {}
