package com.alaa.ragdocs.service;

import com.alaa.ragdocs.dto.ParsedPdf;
import com.alaa.ragdocs.exception.PdfParsingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Extracts text from PDF files.
 * <p>
 * This is the simplest part of the project — PDFBox does the heavy lifting.
 * We just load the PDF and extract all text from all pages.
 * <p>
 * In a production system you might handle:
 * - Scanned PDFs (would need OCR like Tesseract)
 * - Tables and formatting
 * - Images with text
 * <p>
 * For now, text extraction only
 */

@Service
public class PdfParserService {

    public ParsedPdf parsePdf(MultipartFile file) {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            int pages = document.getNumberOfPages();
            return new ParsedPdf(text, pages);
        } catch (IOException e) {
            throw new PdfParsingException(
                    "Failed to parse PDF: " + file.getOriginalFilename(), e
            );
        }
    }
}
