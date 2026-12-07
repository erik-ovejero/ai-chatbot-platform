
package com.aichatbot.platform.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

@Service
public class ConversationService {

    private final Map<String, List<Map<String, Object>>> sessions =
            new ConcurrentHashMap<>();

    public List<Map<String, Object>> getHistory(String sessionId) {

        List<Map<String, Object>> history =
                sessions.get(sessionId);

        if (history == null) {
            return new ArrayList<>();
        }

        synchronized (history) {
            return new ArrayList<>(history);
        }
    }

    public void addMessage(
            String sessionId,
            String role,
            String message) {

        List<Map<String, Object>> history =
                sessions.computeIfAbsent(
                    sessionId,
                    id -> new ArrayList<>()
                );

        Map<String, Object> content = Map.of(
            "role", role,
            "parts", List.of(
                Map.of("text", message)
            )
        );

        synchronized (history) {
            history.add(content);
        }
    }

    public void clearHistory(String sessionId) {
        sessions.remove(sessionId);
    }
}
