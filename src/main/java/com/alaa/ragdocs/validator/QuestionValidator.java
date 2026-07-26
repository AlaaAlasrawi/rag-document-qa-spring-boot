package com.alaa.ragdocs.validator;

import com.alaa.ragdocs.exception.InvalidQuestionException;
import com.alaa.ragdocs.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Validates question requests before processing.
 */
@Component
@RequiredArgsConstructor
public class QuestionValidator {

    private final DocumentRepository documentRepository;

    /**
     * Validate a question request.
     *
     * @param question   the user's question
     * @param documentId optional document ID to search within
     * @throws InvalidQuestionException if validation fails
     */
    public void validate(String question, Long documentId) {
        if (question == null || question.trim().isEmpty()) {
            throw new InvalidQuestionException("Question cannot be empty.");
        }

        if (question.length() > 5000) {
            throw new InvalidQuestionException(
                    "Question is too long. Maximum 5000 characters allowed."
            );
        }

        if (documentId != null && !documentRepository.existsById(documentId)) {
            throw new InvalidQuestionException(
                    "Document with ID " + documentId + " not found."
            );
        }
    }
}
