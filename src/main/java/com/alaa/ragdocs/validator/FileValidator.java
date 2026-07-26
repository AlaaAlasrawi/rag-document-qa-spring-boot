package com.alaa.ragdocs.validator;

import com.alaa.ragdocs.exception.InvalidFileException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * Validates uploaded files before processing.
 *
 * Why a separate validator class?
 * - Keeps validation rules in one place (easy to find and update)
 * - The service stays focused on business logic
 * - Easy to add new validations without touching the service
 * - Reusable across multiple services if needed
 */
@Component
public class FileValidator {

    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB

    /**
     * Validate an uploaded file for the RAG pipeline.
     *
     * @param file the uploaded file
     * @throws InvalidFileException if validation fails
     */
    public void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("File is empty. Please upload a valid PDF.");
        }

        if (!"application/pdf".equals(file.getContentType())) {
            throw new InvalidFileException(
                    "Only PDF files are supported. Received: " + file.getContentType()
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new InvalidFileException(
                    "File size exceeds 50MB limit. Size: " + (file.getSize() / (1024 * 1024)) + "MB"
            );
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            throw new InvalidFileException(
                    "File must have a .pdf extension. Received: " + filename
            );
        }
    }
}
