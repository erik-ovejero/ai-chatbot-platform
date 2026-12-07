
package com.aichatbot.platform.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.aichatbot.platform.config.BusinessProfiles;
import com.aichatbot.platform.dto.ChatRequest;
import com.aichatbot.platform.dto.ChatResponse;

@Service
public class ChatService {

    private final GeminiService geminiService;
    private final ConversationService conversationService;
    private final BusinessProfiles businessProfiles;

    public ChatService(
            GeminiService geminiService,
            ConversationService conversationService,
            BusinessProfiles businessProfiles) {

        this.geminiService = geminiService;
        this.conversationService = conversationService;
        this.businessProfiles = businessProfiles;
    }

    public synchronized ChatResponse processMessage(
            ChatRequest request) {

        BusinessProfiles.Profile business = businessProfiles.resolve(request.businessId());
        String sessionId = request.sessionId();

        if (sessionId == null || sessionId.isBlank()) {
            sessionId = UUID.randomUUID().toString();
        }

        String businessSessionId = business.id() + ":" + sessionId;
        List<Map<String, Object>> history =
                conversationService.getHistory(businessSessionId);

        history.add(Map.of(
            "role", "user",
            "parts", List.of(
                Map.of("text", request.message())
            )
        ));

        GeminiService.Generation generation = geminiService.generateResponse(
                history, request.model(), business.systemInstruction());

        conversationService.addMessage(
            businessSessionId, "user", request.message());

        conversationService.addMessage(
            businessSessionId, "model", generation.reply());

        return new ChatResponse(generation.reply(), sessionId, generation.model());
    }
}
