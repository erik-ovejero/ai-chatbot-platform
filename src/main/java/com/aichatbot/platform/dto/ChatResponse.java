package com.aichatbot.platform.dto;

public record ChatResponse(
    String reply,
    String sessionId,
    String model
) {}
