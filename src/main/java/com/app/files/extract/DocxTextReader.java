package com.app.files.extract;

import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
public class DocxTextReader implements DocumentTextReader {

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(mimeType)
                || "docx".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        StringBuilder text = new StringBuilder();
        List<ExtractionWarning> warnings = new ArrayList<>();
        int tables = 0;
        try (XWPFDocument document = new XWPFDocument(input)) {
            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String line = paragraph.getText();
                    if (line != null && !line.isBlank()) {
                        text.append(line.strip()).append("\n\n");
                    }
                } else if (element instanceof XWPFTable) {
                    tables++;
                }
            }
        } catch (Exception e) {
            throw new IOException("Failed to parse DOCX: " + e.getMessage(), e);
        }
        if (tables > 0) {
            warnings.add(new ExtractionWarning("DOCX_TABLES_SKIPPED", "Tables skipped: " + tables));
        }
        return new TextContent(text.toString(), warnings);
    }
}
