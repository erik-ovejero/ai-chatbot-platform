package com.aichatbot.platform.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
    @NotBlank String message,
    String sessionId,
    String model,
    String businessId
) {}
