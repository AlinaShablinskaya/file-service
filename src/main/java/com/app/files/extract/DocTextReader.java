package com.app.files.extract;

import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class DocTextReader implements DocumentTextReader {

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/msword".equals(mimeType) || "doc".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        try (WordExtractor extractor = new WordExtractor(new HWPFDocument(input))) {
            StringBuilder text = new StringBuilder();
            for (String paragraph : extractor.getParagraphText()) {
                if (paragraph != null && !paragraph.isBlank()) {
                    text.append(paragraph.strip()).append("\n\n");
                }
            }
            return DocumentTextReader.TextContent.of(text.toString());
        } catch (IOException e) {
            throw new IOException("Failed to parse DOC: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new IOException("Failed to parse DOC: " + e.getMessage(), e);
        }
    }
}
