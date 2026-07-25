package com.alaa.ragdocs.dto;

public record QuestionRequest(
        String question,
        Long documentId  // optional: null = search all documents
) {}
