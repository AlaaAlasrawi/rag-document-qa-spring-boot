package com.alaa.ragdocs.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Each chunk = a piece of text from a document + its vector embedding.
 * <p>
 * HOW IT WORKS:
 * 1. A PDF is split into ~500-word chunks (with overlap)
 * 2. Each chunk is sent to an embedding API → returns a float[] of 1536 numbers
 * 3. That float[] is stored in the 'embedding' column (pgvector type)
 * 4. When user asks a question, we embed the question to
 * 5. We find chunks whose embedding is closest to the question's embedding
 * → that's "semantic search" / "similarity search"
 */
@Entity
@Table(name = "document_chunks")
@Data
@NoArgsConstructor
public class DocumentChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    /**
     * The actual text content of this chunk
     */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    /**
     * Which chunk number this is (0, 1, 2...)
     */
    private int chunkIndex;

    /**
     * Which page(s) this chunk came from
     */
    private int pageStart;
    private int pageEnd;

    /**
     * The vector embedding - stored as a pgvector column.
     * We store it as a String here and use native SQL for vector operations.
     * Format: "[0.123, -0.456, 0.789, ...]" (1536 dimensions for OpenAI)
     */
    @Column(columnDefinition = "TEXT")
    private String embedding;
}
