package com.alaa.ragdocs.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

/**
 * Extracts text from PDF files.
 *
 * This is the simplest part of the project — PDFBox does the heavy lifting.
 * We just load the PDF and extract all text from all pages.
 *
 * In a production system you might handle:
 * - Scanned PDFs (would need OCR like Tesseract)
 * - Tables and formatting
 * - Images with text
 *
 * For now, text extraction is enough for a strong portfolio project.
 */
@Service
public class PdfParserService {

    public record ParsedPdf(String text, int pageCount) {}

    public ParsedPdf parsePdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            int pages = document.getNumberOfPages();
            return new ParsedPdf(text, pages);
        }
    }
}
