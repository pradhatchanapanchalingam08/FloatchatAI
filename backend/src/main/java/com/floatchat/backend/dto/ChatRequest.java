package com.floatchat.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ChatRequest {
    @NotBlank(message = "Message cannot be empty")
    @Size(max = 500, message = "Message must be at most 500 characters")
    private String message;

    @Pattern(regexp = "en|hi|ta", message = "Language must be en, hi or ta")
    private String language = "en";
}
