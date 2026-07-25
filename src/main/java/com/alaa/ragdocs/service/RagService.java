package com.alaa.ragdocs.service;

import com.alaa.ragdocs.entity.Document;
import com.alaa.ragdocs.entity.DocumentChunk;
import com.alaa.ragdocs.repository.DocumentChunkRepository;
import com.alaa.ragdocs.repository.DocumentRepository;
import com.alaa.ragdocs.service.AiChatService.ChunkWithMeta;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

/**
 * THE ORCHESTRATOR — ties everything together.
 *
 * Upload flow:  PDF → parse → chunk → embed → store
 * Query flow:   Question → embed → search → build prompt → AI answer
 *
 * This is the service your controller calls.
 */
@Service
@RequiredArgsConstructor
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    private final PdfParserService pdfParserService;
    private final ChunkingService chunkingService;
    private final EmbeddingService embeddingService;
    private final AiChatService aiChatService;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;

    @Value("${rag.top-k:5}")
    private int topK;

    // ============================================================
    // UPLOAD FLOW: PDF → parse → chunk → embed → store
    // ============================================================

    public Document uploadDocument(MultipartFile file) throws IOException {
        log.info("📄 Uploading document: {}", file.getOriginalFilename());

        // Step 1: Parse PDF → extract text
        PdfParserService.ParsedPdf parsed = pdfParserService.parsePdf(file);
        log.info("   Extracted {} pages of text", parsed.pageCount());

        // Step 2: Create document record
        Document doc = new Document();
        doc.setFileName(file.getOriginalFilename());
        doc.setOriginalName(file.getOriginalFilename());
        doc.setTotalPages(parsed.pageCount());
        doc = documentRepository.save(doc);

        // Step 3: Split text into chunks
        List<String> chunks = chunkingService.chunkText(parsed.text());
        log.info("   Split into {} chunks", chunks.size());
        doc.setTotalChunks(chunks.size());
        documentRepository.save(doc);

        // Step 4: Embed each chunk and store
        // Using batch embedding for efficiency
        List<String> embeddings = embeddingService.getEmbeddings(chunks);

        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunk chunk = new DocumentChunk();
            chunk.setDocument(doc);
            chunk.setContent(chunks.get(i));
            chunk.setChunkIndex(i);
            chunk.setPageStart(1);  // Simplified — could track per-page
            chunk.setPageEnd(parsed.pageCount());
            chunk.setEmbedding(embeddings.get(i));
            chunkRepository.save(chunk);
        }

        log.info("✅ Document processed: {} chunks embedded", chunks.size());
        return doc;
    }

    // ============================================================
    // QUERY FLOW: Question → embed → search → AI answer
    // ============================================================

    public String askQuestion(String question, Long documentId) {
        log.info("❓ Question: {}", question);

        // Step 1: Embed the question (same process as embedding chunks)
        String questionEmbedding = embeddingService.getEmbedding(question);

        // Step 2: Find similar chunks using pgvector
        List<DocumentChunk> similarChunks;
        if (documentId != null) {
            similarChunks = chunkRepository.findSimilarChunksInDocument(
                    documentId, questionEmbedding, topK
            );
        } else {
            similarChunks = chunkRepository.findSimilarChunks(
                    questionEmbedding, topK
            );
        }

        log.info("   Found {} relevant chunks", similarChunks.size());

        if (similarChunks.isEmpty()) {
            return "No documents have been uploaded yet, or no relevant " +
                    "information was found. Please upload a document first.";
        }

        // Step 3: Convert to ChunkWithMeta for the AI service
        List<ChunkWithMeta> contextChunks = similarChunks.stream()
                .map(chunk -> new ChunkWithMeta(
                        chunk.getContent(),
                        chunk.getDocument().getFileName(),
                        chunk.getPageStart(),
                        chunk.getPageEnd(),
                        chunk.getChunkIndex()
                ))
                .toList();

        // Step 4: Send to AI with context
        String answer = aiChatService.askQuestion(question, contextChunks);
        log.info("✅ Answer generated");

        return answer;
    }
}
