package com.floatchat.backend.controller;

import com.floatchat.backend.dto.ChatHistoryItem;
import com.floatchat.backend.dto.ChatRequest;
import com.floatchat.backend.dto.ChatResponseDTO;
import com.floatchat.backend.model.User;
import com.floatchat.backend.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** AI Chat: natural language -> data + chart + map + insight. */
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/query")
    public ResponseEntity<ChatResponseDTO> query(@Valid @RequestBody ChatRequest request, @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(chatService.handleQuery(request, user));
    }

    @GetMapping("/suggestions")
    public ResponseEntity<List<String>> suggestions() {
        return ResponseEntity.ok(chatService.suggestions());
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatHistoryItem>> history(@AuthenticationPrincipal User user,
                                                         @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(chatService.history(user, limit));
    }
}
