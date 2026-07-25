package com.alaa.ragdocs.controller;

import com.alaa.ragdocs.dto.AnswerResponse;
import com.alaa.ragdocs.dto.QuestionRequest;
import com.alaa.ragdocs.entity.Document;
import com.alaa.ragdocs.repository.DocumentRepository;
import com.alaa.ragdocs.service.EmbeddingService;
import com.alaa.ragdocs.service.RagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*") // For React frontend — restrict in production
public class RagController {
    private final RagService ragService;
    private final DocumentRepository documentRepository;
    private final EmbeddingService embeddingService;


    /**
     * POST /api/documents/upload
     * Upload a PDF document for processing.
     * <p>
     * Test with:
     * curl -X POST http://localhost:8080/api/documents/upload \
     * -F "file=@your-document.pdf"
     */
    @PostMapping("/documents/upload")
    public ResponseEntity<Document> uploadDocument(
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        if (!"application/pdf".equals(file.getContentType())) {
            return ResponseEntity.badRequest().build();
        }
        Document doc = ragService.uploadDocument(file);
        return ResponseEntity.ok(doc);
    }

    /**
     * GET /api/documents
     * List all uploaded documents.
     */
    @GetMapping("/documents")
    public ResponseEntity<List<Document>> listDocuments() {
        return ResponseEntity.ok(documentRepository.findAll());
    }

    /**
     * POST /api/ask
     * Ask a question about your documents.
     * <p>
     * Test with:
     * curl -X POST http://localhost:8080/api/ask \
     * -H "Content-Type: application/json" \
     * -d '{"question": "What is the main topic?", "documentId": 1}'
     */
    @PostMapping("/ask")
    public ResponseEntity<AnswerResponse> askQuestion(
            @RequestBody QuestionRequest request
    ) {
        String answer = ragService.askQuestion(
                request.question(),
                request.documentId()
        );
        return ResponseEntity.ok(new AnswerResponse(
                answer,
                request.question(),
                request.documentId()
        ));
    }

    /**
     * GET /api/test-embedding
     * Calls the Gemini embedding API directly with a fixed string,
     * to test the embedding call in isolation without uploading a file.
     */
    @GetMapping("/test-embedding")
    public ResponseEntity<String> testEmbedding() {
        String embedding = embeddingService.getEmbedding("hello world");
        return ResponseEntity.ok(embedding);
    }

    /**
     * GET /api/health
     * Simple health check.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "running"));
    }
}
