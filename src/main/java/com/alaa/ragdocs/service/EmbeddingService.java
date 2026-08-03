package com.alaa.ragdocs.service;

import com.alaa.ragdocs.exception.EmbeddingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.gemini.api-key}")
    private String apiKey;

    @Value("${ai.gemini.embedding-model:gemini-embedding-001}")
    private String model;

    @PostConstruct
    public void logApiKeyPrefix() {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key is missing/blank at startup!");
        } else {
            log.info("Gemini API key loaded, first 10 chars: {}",
                    apiKey.substring(0, Math.min(10, apiKey.length())));
        }
    }

    /**
     * Convert text into a vector embedding using Gemini.
     */
    public String getEmbedding(String text) {
        try {
            // Build the full URL directly (no URI template issues)
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":embedContent?key=" + apiKey;

            // Gemini expects just "content", no "model" field in body
            Map<String, Object> requestBody = Map.of(
                    "content", Map.of(
                            "parts", List.of(Map.of("text", text))
                    )
            );

            WebClient client = WebClient.create();

            String response = client.post()
                    .uri(url)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .exchangeToMono(clientResponse -> {
                        if (clientResponse.statusCode().isError()) {
                            return clientResponse.bodyToMono(String.class)
                                    .defaultIfEmpty("<empty body>")
                                    .flatMap(errorBody -> {
                                        log.error("Gemini API returned {} - body: {}",
                                                clientResponse.statusCode(), errorBody);
                                        return Mono.error(new RuntimeException(
                                                "Gemini API " + clientResponse.statusCode()
                                                        + ": " + errorBody));
                                    });
                        }
                        return clientResponse.bodyToMono(String.class);
                    })
                    .block();

            log.debug("Gemini response: {}", response);

            JsonNode root = objectMapper.readTree(response);
            JsonNode values = root.path("embedding").path("values");

            if (values.isMissingNode()) {
                log.error("Unexpected response: {}", response);
                throw new RuntimeException("No embedding in response: " + response);
            }

            return values.toString();

        } catch (Exception e) {
            log.error("Failed to get embedding: {}", e.getMessage());
            throw new EmbeddingException("Embedding API call failed: " + e.getMessage(), e);
        }
    }

    /**
     * Embed multiple texts one by one.
     */
    public List<String> getEmbeddings(List<String> texts) {
        List<String> embeddings = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            log.info("   Embedding chunk {}/{}", i + 1, texts.size());
            embeddings.add(getEmbedding(texts.get(i)));
        }
        return embeddings;
    }
}