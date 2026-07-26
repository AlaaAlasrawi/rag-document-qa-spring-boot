package com.alaa.ragdocs.service;

import com.alaa.ragdocs.entity.Document;
import com.alaa.ragdocs.entity.DocumentChunk;
import com.alaa.ragdocs.repository.DocumentChunkRepository;
import com.alaa.ragdocs.repository.DocumentRepository;
import com.alaa.ragdocs.service.AiChatService.ChunkWithMeta;
import com.alaa.ragdocs.validator.FileValidator;
import com.alaa.ragdocs.validator.QuestionValidator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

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
    private final FileValidator fileValidator;
    private final QuestionValidator questionValidator;

    @Value("${rag.top-k:5}")
    private int topK;

    // ============================================================
    // UPLOAD FLOW
    // ============================================================

    public Document uploadDocument(MultipartFile file) {
        // Validate first — fails fast with a clear error message
        fileValidator.validatePdf(file);

        log.info("Uploading document: {}", file.getOriginalFilename());

        try {
            PdfParserService.ParsedPdf parsed = pdfParserService.parsePdf(file);
            log.info("Extracted {} pages of text", parsed.pageCount());

            Document doc = new Document();
            doc.setFileName(file.getOriginalFilename());
            doc.setTotalPages(parsed.pageCount());
            doc = documentRepository.save(doc);

            List<String> chunks = chunkingService.chunkText(parsed.text());
            log.info("Split into {} chunks", chunks.size());

            doc.setTotalChunks(chunks.size());
            documentRepository.save(doc);

            List<String> embeddings = embeddingService.getEmbeddings(chunks);

            for (int i = 0; i < chunks.size(); i++) {
                DocumentChunk chunk = new DocumentChunk();
                chunk.setDocument(doc);
                chunk.setContent(chunks.get(i));
                chunk.setChunkIndex(i);
                chunk.setPageStart(1);
                chunk.setPageEnd(parsed.pageCount());
                chunk.setEmbedding(embeddings.get(i));
                chunkRepository.save(chunk);
            }

            log.info("Document processed: {} chunks embedded", chunks.size());
            return doc;

        } catch (IOException e) {
            throw new RuntimeException("Failed to read PDF file: " + file.getOriginalFilename(), e);
        }
    }

    // ============================================================
    // QUERY FLOW
    // ============================================================

    public String askQuestion(String question, Long documentId) {
        // Validate first — checks empty question, length, and document existence
        questionValidator.validate(question, documentId);

        log.info("Question: {}", question);

        String questionEmbedding = embeddingService.getEmbedding(question);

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

        log.info("Found {} relevant chunks", similarChunks.size());

        if (similarChunks.isEmpty()) {
            return "No relevant information was found in the uploaded documents.";
        }

        List<ChunkWithMeta> contextChunks = similarChunks.stream()
                .map(chunk -> new ChunkWithMeta(
                        chunk.getContent(),
                        chunk.getDocument().getFileName(),
                        chunk.getPageStart(),
                        chunk.getPageEnd(),
                        chunk.getChunkIndex()
                ))
                .toList();

        String answer = aiChatService.askQuestion(question, contextChunks);
        log.info("Answer generated successfully");

        return answer;
    }
}
