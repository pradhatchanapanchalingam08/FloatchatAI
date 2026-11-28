package com.floatchat.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Rich chat response returned to the frontend: a natural-language answer plus
 * structured chart/map data so the UI can render visuals inline in the chat
 * thread, exactly as required by the FloatChat brief.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponseDTO {
    private String intent;
    private String answerText;
    private String insightText;
    private List<Map<String, Object>> chartSeries;   // [{label, temperature, salinity, date}, ...]
    private List<Map<String, Object>> mapPoints;      // [{lat, lon, wmoId, value}, ...]
    private Map<String, Object> anomaly;              // nullable anomaly-detection payload
    private Map<String, Object> prediction;           // nullable forecast payload
}
