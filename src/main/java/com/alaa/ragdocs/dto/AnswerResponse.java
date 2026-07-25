package com.alaa.ragdocs.dto;

public record AnswerResponse(
        String answer,
        String question,
        Long documentId
) {}
