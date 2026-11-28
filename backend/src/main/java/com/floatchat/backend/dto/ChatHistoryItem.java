package com.floatchat.backend.dto;

import java.time.LocalDateTime;

public record ChatHistoryItem(Long id, String queryText, String detectedIntent, String responseSummary, LocalDateTime createdAt) {}
