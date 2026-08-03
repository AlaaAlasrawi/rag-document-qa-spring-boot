package com.alaa.ragdocs.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Catches all exceptions thrown by any controller and returns
 * consistent JSON error responses.
 * <p>
 * Without this, Spring returns HTML error pages — ugly and unhelpful for APIs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidFile(InvalidFileException e) {
        return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
    }

    @ExceptionHandler(InvalidQuestionException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidQuestion(InvalidQuestionException e) {
        return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException e) {
        return ResponseEntity.internalServerError().body(errorBody(e.getMessage()));
    }

    @ExceptionHandler(PdfParsingException.class)
    public ResponseEntity<Map<String, Object>> handlePdfParsing(PdfParsingException e) {
        return ResponseEntity.badRequest().body(errorBody(e.getMessage()));
    }

    @ExceptionHandler(EmbeddingException.class)
    public ResponseEntity<Map<String, Object>> handleEmbedding(EmbeddingException e) {
        return ResponseEntity.internalServerError().body(errorBody(e.getMessage()));
    }

    @ExceptionHandler(ChatException.class)
    public ResponseEntity<Map<String, Object>> handleChat(ChatException e) {
        return ResponseEntity.internalServerError().body(errorBody(e.getMessage()));
    }
    
    /**
     * Build a consistent error response body.
     * Every error response has the same structure — makes frontend parsing easy.
     */
    private Map<String, Object> errorBody(String message) {
        return Map.of(
                "error", message,
                "timestamp", LocalDateTime.now().toString()
        );
    }
}
