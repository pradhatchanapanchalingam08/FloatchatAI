package com.floatchat.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DatasetDto(Long id, String name, String source, String status, int rowsImported, int rowsRejected,
                         String message, String uploadedBy, LocalDateTime createdAt, List<String> sampleErrors) {}
