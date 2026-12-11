package com.app.files.extract;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfTextReader implements DocumentTextReader {

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/pdf".equals(mimeType) || "pdf".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        byte[] bytes = input.readAllBytes();
        String text;
        try (PDDocument document = Loader.loadPDF(bytes)) {
            text = new PDFTextStripper().getText(document);
        } catch (Exception e) {
            throw new IOException("Failed to parse PDF: " + e.getMessage(), e);
        }
        List<ExtractionWarning> warnings = new ArrayList<>();
        if (text.isBlank()) {
            warnings.add(new ExtractionWarning("PDF_NO_TEXT_LAYER",
                    "PDF has no extractable text (scanned images only?)"));
        }
        return new TextContent(text, warnings);
    }
}
