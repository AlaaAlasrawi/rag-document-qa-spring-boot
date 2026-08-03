package com.alaa.ragdocs.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * CHUNKING = splitting a big document into smaller pieces.
 * <p>
 * WHY? Because:
 * 1. AI models have a token limit (can't send entire book at once)
 * 2. Embeddings work better on focused, smaller text
 * 3. When we search, we want specific paragraphs, not entire chapters
 * <p>
 * WHY OVERLAP? So we don't lose context at chunk boundaries.
 * Example: If a sentence starts at the end of chunk 1 and finishes
 * at the start of chunk 2, the overlap ensures both chunks contain
 * the full sentence.
 * <p>
 * RAG chunking strategy used here -> Fixed-Size Chunking with Sliding Window Overlap
 */
@Service
public class ChunkingService {

    @Value("${rag.chunk-size:500}")
    private int chunkSize;

    @Value("${rag.chunk-overlap:50}")
    private int chunkOverlap;

    /**
     * Split text into overlapping chunks.
     * <p>
     * Example with chunkSize=10, overlap=3:
     * Text: "The cat sat on the mat and the dog ran fast and jumped high"
     * Chunk 1: "The cat sat on the mat and the dog ran"      (words 0-9)
     * Chunk 2: "the dog ran fast and jumped high"              (words 7-13)
     * ^^^^^^^^^^^ this is the overlap (words 7-9) -> so both chunks contain the full sentence.
     */
    public List<String> chunkText(String text) {
        // Split by whitespace, keeping it simple
        String[] words = text.split("\\s+");
        List<String> chunks = new ArrayList<>();

        int start = 0;
        while (start < words.length) {
            int end = Math.min(start + chunkSize, words.length);

            // Join the words back into a string
            StringBuilder chunk = new StringBuilder();
            for (int i = start; i < end; i++) {
                if (i > start) chunk.append(" ");
                chunk.append(words[i]);
            }

            String chunkText = chunk.toString().trim();
            if (!chunkText.isEmpty()) {
                chunks.add(chunkText);
            }

            // Move start forward by (chunkSize - overlap)
            // This creates the overlapping window
            start += (chunkSize - chunkOverlap);
        }

        return chunks;
    }
}
