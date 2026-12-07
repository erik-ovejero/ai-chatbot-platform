package com.aichatbot.platform.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GeminiService {
    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
    private static final Duration COOLDOWN = Duration.ofSeconds(30);

    private final RestClient restClient;
    private final boolean apiKeyConfigured;
    private final List<String> models;
    private final Map<String, Instant> retryAfter = new ConcurrentHashMap<>();

    public GeminiService(
            @Value("${gemini.api.key}") String apiKey,
            @Value("${gemini.api.url}") String apiUrl,
            @Value("${gemini.api.model}") String primaryModel,
            @Value("${gemini.api.fallback-models:}") String fallbackModels) {

        apiKeyConfigured = !apiKey.isBlank();
        models = Arrays.stream((primaryModel + "," + fallbackModels).split(","))
                .map(String::strip)
                .filter(model -> !model.isEmpty())
                .distinct()
                .toList();
        if (models.isEmpty()) {
            throw new IllegalArgumentException("Configure at least one Gemini model");
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(18));

        restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .requestFactory(requestFactory)
                .defaultHeader("x-goog-api-key", apiKey)
                .build();
    }

    public List<String> availableModels() {
        return models;
    }

    public Generation generateResponse(List<Map<String, Object>> history, String preferredModel, String systemInstruction) {
        List<String> candidates = new ArrayList<>(models);
        if (preferredModel != null && !preferredModel.isBlank() && !preferredModel.equals("auto")) {
            if (!candidates.remove(preferredModel)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El modelo seleccionado no está configurado.");
            }
            candidates.addFirst(preferredModel);
        }

        if (!apiKeyConfigured) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Falta configurar GEMINI_API_KEY en el servidor.");
        }

        Map<String, Object> requestBody = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", history
        );

        for (String model : candidates) {
            if (Instant.now().isBefore(retryAfter.getOrDefault(model, Instant.EPOCH))) {
                continue;
            }

            try {
                GeminiReply response = restClient.post()
                        .uri("/models/{model}:generateContent", model)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(requestBody)
                        .retrieve()
                        .body(GeminiReply.class);
                return new Generation(readReply(response), model);
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                log.warn("Gemini model {} returned HTTP {}", model, status);
                if (status != 404 && status != 408 && status != 429 && !e.getStatusCode().is5xxServerError()) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "Gemini rechazó la solicitud. Revisá la configuración y los permisos de la API.");
                }
            } catch (ResourceAccessException e) {
                log.warn("Gemini model {} did not respond", model);
                if (Thread.currentThread().isInterrupted()) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "La conexión con Gemini se interrumpió.");
                }
            }
            retryAfter.put(model, Instant.now().plus(COOLDOWN));
        }

        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Los modelos configurados de Gemini no están disponibles en este momento. Probá de nuevo en unos segundos.");
    }

    private String readReply(GeminiReply response) {
        if (response != null && response.candidates() != null && !response.candidates().isEmpty()) {
            Content content = response.candidates().getFirst().content();
            if (content != null && content.parts() != null) {
                StringBuilder reply = new StringBuilder();
                for (Part part : content.parts()) {
                    if (!Boolean.TRUE.equals(part.thought()) && part.text() != null) {
                        reply.append(part.text());
                    }
                }
                if (!reply.toString().isBlank()) {
                    return reply.toString();
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Gemini no devolvió una respuesta de texto.");
    }

    public record Generation(String reply, String model) {}

    private record GeminiReply(List<Candidate> candidates) {}
    private record Candidate(Content content) {}
    private record Content(List<Part> parts) {}
    private record Part(String text, Boolean thought) {}
}
