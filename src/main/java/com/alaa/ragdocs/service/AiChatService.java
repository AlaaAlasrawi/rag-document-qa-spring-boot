package com.alaa.ragdocs.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

/**
 * THE BRAIN — sends the retrieved chunks + user question to Gemini.
 * <p>
 * Same concept as before: we build a prompt with context + question,
 * send it to the AI, and get an answer back.
 * <p>
 * Only the API format changed — the RAG logic is identical.
 */
@Service
public class AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.gemini.api-key}")
    private String apiKey;

    @Value("${ai.gemini.chat-model:gemini-2.0-flash}")
    private String chatModel;

    public AiChatService() {
        this.webClient = WebClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }

    private static final String SYSTEM_PROMPT = """
            You are a helpful document Q&A assistant. Your job is to answer
            questions based ONLY on the provided context from uploaded documents.
            
            Rules:
            1. ONLY use information from the provided context chunks
            2. If the context doesn't contain enough information to answer,
               say "I couldn't find enough information in the documents to answer this."
            3. After your answer, cite which chunk numbers you used
            4. Be concise but thorough
            5. If the question is ambiguous, explain what you found and ask for clarification
            
            Format your citations like: [Source: Chunk 1, 3]
            """;

    /**
     * Build the full prompt with context and send to Gemini.
     * <p>
     * Gemini API format:
     * POST /v1beta/models/{model}:generateContent?key={apiKey}
     * Body: {
     * "system_instruction": { "parts": [{ "text": "system prompt" }] },
     * "contents": [{ "parts": [{ "text": "user message" }] }],
     * "generationConfig": { "temperature": 0.3 }
     * }
     */
    public String askQuestion(String question, List<ChunkWithMeta> contextChunks) {
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("=== DOCUMENT CONTEXT ===\n\n");

        for (int i = 0; i < contextChunks.size(); i++) {
            ChunkWithMeta chunk = contextChunks.get(i);
            contextBuilder.append(String.format(
                    "--- Chunk %d (from: %s, pages %d-%d) ---\n%s\n\n",
                    i + 1,
                    chunk.fileName(),
                    chunk.pageStart(),
                    chunk.pageEnd(),
                    chunk.content()
            ));
        }

        String userMessage = contextBuilder + "\n=== QUESTION ===\n" + question;

        try {
            Map<String, Object> requestBody = Map.of(
                    "system_instruction", Map.of(
                            "parts", List.of(Map.of("text", SYSTEM_PROMPT))
                    ),
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", userMessage)))
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.3
                    )
            );

            String response = webClient.post()
                    .uri("/v1beta/models/{model}:generateContent?key={key}", chatModel, apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(response);
            return root.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e) {
            log.error("AI chat request failed: {}", e.getMessage());
            throw new RuntimeException("Failed to get AI response", e);
        }
    }

    public record ChunkWithMeta(
            String content,
            String fileName,
            int pageStart,
            int pageEnd,
            int chunkIndex
    ) {
    }
}
