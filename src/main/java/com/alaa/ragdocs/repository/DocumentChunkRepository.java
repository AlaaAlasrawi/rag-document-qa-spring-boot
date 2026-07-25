package com.alaa.ragdocs.repository;

import com.alaa.ragdocs.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

    /**
     * THIS IS THE MAGIC QUERY ✨
     *
     * <=> is pgvector's cosine distance operator.
     * It compares the question's embedding against every chunk's embedding
     * and returns the most similar ones.
     *
     * Think of it like: "find the 5 paragraphs whose meaning is closest
     * to the meaning of the user's question"
     *
     * The ::vector cast tells PostgreSQL to treat our text column as a vector.
     */
    @Query(value = """
        SELECT * FROM document_chunks
        WHERE embedding IS NOT NULL
        ORDER BY embedding::vector <=> CAST(:queryEmbedding AS vector)
        LIMIT :topK
        """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunks(
            @Param("queryEmbedding") String queryEmbedding,
            @Param("topK") int topK
    );

    /**
     * Same query but filtered to a specific document.
     * Use when user wants to ask about a particular uploaded file.
     */
    @Query(value = """
        SELECT * FROM document_chunks
        WHERE document_id = :documentId
          AND embedding IS NOT NULL
        ORDER BY embedding::vector <=> CAST(:queryEmbedding AS vector)
        LIMIT :topK
        """, nativeQuery = true)
    List<DocumentChunk> findSimilarChunksInDocument(
            @Param("documentId") Long documentId,
            @Param("queryEmbedding") String queryEmbedding,
            @Param("topK") int topK
    );

    List<DocumentChunk> findByDocumentId(Long documentId);
}
