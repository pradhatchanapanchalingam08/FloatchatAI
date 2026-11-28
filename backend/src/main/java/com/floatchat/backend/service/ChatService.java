package com.floatchat.backend.service;

import com.floatchat.backend.dto.ChatHistoryItem;
import com.floatchat.backend.dto.ChatRequest;
import com.floatchat.backend.dto.ChatResponseDTO;
import com.floatchat.backend.exception.AiServiceUnavailableException;
import com.floatchat.backend.model.QueryLog;
import com.floatchat.backend.model.User;
import com.floatchat.backend.repository.QueryLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Gateway to the Python AI service. It is the ONLY class that knows the AI service exists, so the
 * NLU backend can be replaced without touching controllers or the frontend.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP = new ParameterizedTypeReference<>() {};
    private static final List<String> FALLBACK_SUGGESTIONS = List.of(
            "Show sea temperature near Chennai",
            "Compare Bay of Bengal temperatures between 2023 and 2025",
            "Show salinity in Arabian Sea",
            "Which ARGO floats were active near Chennai?",
            "Predict temperature for Arabian Sea",
            "Any temperature anomalies in Bay of Bengal?");

    private final RestClient aiServiceClient;
    private final QueryLogRepository queryLogRepository;

    @SuppressWarnings("unchecked")
    public ChatResponseDTO handleQuery(ChatRequest request, User user) {
        Map<String, Object> ai;
        try {
            ai = aiServiceClient.post().uri("/api/v1/chat/query")
                    .body(Map.of("message", request.getMessage(), "language", request.getLanguage()))
                    .retrieve().body(MAP);
        } catch (RestClientException ex) {
            throw new AiServiceUnavailableException("The AI insight service is currently unavailable. Please try again shortly.", ex);
        }
        if (ai == null) throw new AiServiceUnavailableException("The AI service returned an empty response.", null);

        ChatResponseDTO response = ChatResponseDTO.builder()
                .intent((String) ai.getOrDefault("intent", "unknown"))
                .answerText((String) ai.getOrDefault("answer_text", ""))
                .insightText((String) ai.getOrDefault("insight_text", ""))
                .chartSeries((List<Map<String, Object>>) ai.getOrDefault("chart_series", List.of()))
                .mapPoints((List<Map<String, Object>>) ai.getOrDefault("map_points", List.of()))
                .anomaly((Map<String, Object>) ai.get("anomaly"))
                .prediction((Map<String, Object>) ai.get("prediction"))
                .build();

        queryLogRepository.save(QueryLog.builder().user(user).queryText(request.getMessage())
                .detectedIntent(response.getIntent()).responseSummary(response.getAnswerText())
                .language(request.getLanguage()).build());
        return response;
    }

    /** Data-driven suggestions from the AI service; static fallback if it is unreachable. */
    @SuppressWarnings("unchecked")
    public List<String> suggestions() {
        try {
            Map<String, Object> res = aiServiceClient.get().uri("/api/v1/analytics/recommendations").retrieve().body(MAP);
            if (res != null && res.get("suggestions") instanceof List<?> l && !l.isEmpty()) return (List<String>) l;
        } catch (RestClientException ex) {
            log.debug("Suggestions fallback: {}", ex.getMessage());
        }
        return FALLBACK_SUGGESTIONS;
    }

    public List<ChatHistoryItem> history(User user, int limit) {
        return queryLogRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, Math.min(limit, 100))).stream()
                .map(q -> new ChatHistoryItem(q.getId(), q.getQueryText(), q.getDetectedIntent(), q.getResponseSummary(), q.getCreatedAt()))
                .toList();
    }
}
