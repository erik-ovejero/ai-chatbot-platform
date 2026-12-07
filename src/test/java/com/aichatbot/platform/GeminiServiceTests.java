package com.aichatbot.platform;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.aichatbot.platform.config.BusinessProfiles;
import com.aichatbot.platform.dto.ChatRequest;
import com.aichatbot.platform.service.ChatService;
import com.aichatbot.platform.service.ConversationService;
import com.aichatbot.platform.service.GeminiService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class GeminiServiceTests {
    private final List<String> attempts = new CopyOnWriteArrayList<>();
    private final List<String> payloads = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private GeminiService gemini;

    @BeforeEach
    void startGeminiStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1beta/models/", exchange -> {
            try (exchange) {
                String model = exchange.getRequestURI().getPath().split("[/:]")[3];
                attempts.add(model);
                payloads.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                int status = model.equals("busy") ? 503 : model.equals("limited") ? 429 : 200;
                if (status != 200) {
                    exchange.sendResponseHeaders(status, -1);
                    return;
                }
                byte[] body = """
                        {"candidates":[{"content":{"parts":[{"text":"internal","thought":true},
                        {"text":"Hola"}],"role":"model"},"finishReason":"STOP"}],"modelVersion":"working"}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        gemini = new GeminiService("test", "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta",
                "busy", "limited,working");
    }

    @Test
    void returnsServiceUnavailableWhenAllModelsFail() {
        GeminiService unavailable = new GeminiService("test",
                "http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta", "busy", "limited");

        var error = assertThrows(ResponseStatusException.class,
                () -> unavailable.generateResponse(List.of(), "auto", "Test prompt"));
        assertEquals(503, error.getStatusCode().value());
        assertEquals(List.of("busy", "limited"), attempts);
    }

    @AfterEach
    void stopGeminiStub() {
        server.stop(0);
    }

    @Test
    void automaticSkipsUnavailableModelsAndReportsTheOneThatAnswered() {
        assertEquals(new GeminiService.Generation("Hola", "working"), gemini.generateResponse(List.of(), "auto", "Test prompt"));
        assertEquals(List.of("busy", "limited", "working"), attempts);

        assertEquals("working", gemini.generateResponse(List.of(), null, "Test prompt").model());
        assertEquals(List.of("busy", "limited", "working", "working"), attempts);
    }

    @Test
    void selectedModelMovesToTheFrontAndCanFallBack() {
        assertEquals("working", gemini.generateResponse(List.of(), "limited", "Test prompt").model());
        assertEquals(List.of("limited", "busy", "working"), attempts);
    }

    @Test
    void unknownModelIsRejectedBeforeContactingGemini() {
        var error = assertThrows(ResponseStatusException.class,
                () -> gemini.generateResponse(List.of(), "unknown", "Test prompt"));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(attempts.isEmpty());
    }
    @Test
    void usesTheSelectedProfileAndIsolatesHistoryEvenIfSessionIdIsReused() {
        var realEstate = new BusinessProfiles.Profile(
                "real-estate", "Horizon", "Real estate", "Professional", "Welcome", "Only Horizon facts");
        var cafe = new BusinessProfiles.Profile(
                "cafe", "Station Cafe", "Coffee shop", "Warm", "Hello", "Only Station facts");
        var chat = new ChatService(gemini, new ConversationService(),
                new BusinessProfiles(List.of(realEstate, cafe)));

        assertEquals("Hola", chat.processMessage(
                new ChatRequest("first message for Horizon", "shared-id", "working", "real-estate")).reply());
        chat.processMessage(new ChatRequest("question for Station", "shared-id", "working", "cafe"));
        chat.processMessage(new ChatRequest("followup for Horizon", "shared-id", "working", "real-estate"));

        assertTrue(payloads.get(0).contains("Only Horizon facts"));
        assertTrue(payloads.get(1).contains("Only Station facts"));
        assertFalse(payloads.get(1).contains("Only Horizon facts"));
        assertFalse(payloads.get(1).contains("first message for Horizon"));
        assertTrue(payloads.get(2).contains("first message for Horizon"));
        assertFalse(payloads.get(2).contains("question for Station"));
    }

    @Test
    void rejectsUnknownBusinessesBeforeContactingGemini() {
        var cafe = new BusinessProfiles.Profile("cafe", "Station Cafe", "Coffee shop", "Warm", "Hello", "Facts");
        var chat = new ChatService(gemini, new ConversationService(), new BusinessProfiles(List.of(cafe)));

        var error = assertThrows(ResponseStatusException.class,
                () -> chat.processMessage(new ChatRequest("Hello", null, "working", "unknown")));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(attempts.isEmpty());
    }

}
