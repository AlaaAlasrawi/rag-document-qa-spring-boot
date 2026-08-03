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


    @PostMapping("/documents/upload")
    public ResponseEntity<Document> uploadDocument(@RequestParam("file") MultipartFile file) {
        Document doc = ragService.uploadDocument(file);
        return ResponseEntity.ok(doc);
    }

    @GetMapping("/documents")
    public ResponseEntity<List<Document>> listDocuments() {
        return ResponseEntity.ok(documentRepository.findAll());
    }

    @PostMapping("/ask")
    public ResponseEntity<AnswerResponse> askQuestion(@RequestBody QuestionRequest request) {
        String answer = ragService.askQuestion(request.question(), request.documentId());
        return ResponseEntity.ok(new AnswerResponse(answer, request.question(), request.documentId()));
    }

    @GetMapping("/test-embedding")
    public ResponseEntity<String> testEmbedding() {
        String embedding = embeddingService.getEmbedding("hello world");
        return ResponseEntity.ok(embedding);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "running"));
    }
}
