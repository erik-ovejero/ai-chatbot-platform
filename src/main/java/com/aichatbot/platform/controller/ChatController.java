package com.aichatbot.platform.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import com.aichatbot.platform.config.BusinessProfiles;
import com.aichatbot.platform.dto.ChatRequest;
import com.aichatbot.platform.dto.ChatResponse;
import com.aichatbot.platform.service.ChatService;
import com.aichatbot.platform.service.GeminiService;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chatService;
    private final GeminiService geminiService;

    private final BusinessProfiles businessProfiles;

    public ChatController(ChatService chatService, GeminiService geminiService, BusinessProfiles businessProfiles) {
        this.chatService = chatService;
        this.geminiService = geminiService;
        this.businessProfiles = businessProfiles;
    }

    @GetMapping("/health")
    public String health() {
        return "AI Chatbot API is running!";
    }

    @GetMapping("/businesses")
    public List<BusinessProfiles.Summary> businesses() {
        return businessProfiles.businesses().stream().map(BusinessProfiles.Profile::summary).toList();
    }

    @GetMapping("/models")
    public List<String> models() {
        return geminiService.availableModels();
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return chatService.processMessage(request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> chatError(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }
}
