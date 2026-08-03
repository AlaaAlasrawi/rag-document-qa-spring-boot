package com.alaa.ragdocs.service;

import com.alaa.ragdocs.exception.ChatException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * THE BRAIN — sends the retrieved chunks + user question to Groq.
 * <p>
 * Same concept as before: we build a prompt with context + question,
 * send it to the AI, and get an answer back.
 * <p>
 * Only the API format changed — the RAG logic is identical.
 */
@Service
public class AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${ai.groq.api-key}")
    private String apiKey;

    @Value("${ai.groq.chat-model:llama-3.3-70b-versatile}")
    private String chatModel;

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
     * Build the full prompt with context and send to Groq.
     * <p>
     * Groq API format (OpenAI-compatible):
     * POST /openai/v1/chat/completions
     * Body: {
     * "model": "llama-3.3-70b-versatile",
     * "messages": [{ "role": "system", "content": "..." }, { "role": "user", "content": "..." }],
     * "temperature": 0.3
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
                    "model", chatModel,
                    "messages", List.of(
                            Map.of("role", "system", "content", SYSTEM_PROMPT),
                            Map.of("role", "user", "content", userMessage)
                    ),
                    "temperature", 0.3
            );

            String url = "https://api.groq.com/openai/v1/chat/completions";

            WebClient client = WebClient.create();

            String response = client.post()
                    .uri(url)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .bodyValue(requestBody)
                    .exchangeToMono(clientResponse -> {
                        if (clientResponse.statusCode().isError()) {
                            return clientResponse.bodyToMono(String.class)
                                    .defaultIfEmpty("<empty body>")
                                    .flatMap(errorBody -> {
                                        log.error("Groq API returned {} - body: {}",
                                                clientResponse.statusCode(), errorBody);
                                        return Mono.error(new RuntimeException(
                                                "Groq API " + clientResponse.statusCode()
                                                        + ": " + errorBody));
                                    });
                        }
                        return clientResponse.bodyToMono(String.class);
                    })
                    .block();

            JsonNode root = objectMapper.readTree(response);
            return root.path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText();

        } catch (Exception e) {
            log.error("AI chat request failed: {}", e.getMessage());
            throw new ChatException("Failed to get AI response: " + e.getMessage(), e);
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
