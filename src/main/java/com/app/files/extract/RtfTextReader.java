package com.app.files.extract;

import org.springframework.stereotype.Component;

import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.rtf.RTFEditorKit;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class RtfTextReader implements DocumentTextReader {

    private static final Charset WINDOWS_1251 = Charset.forName("windows-1251");

    @Override
    public boolean supports(String mimeType, String extension) {
        return "application/rtf".equals(mimeType)
                || "text/rtf".equals(mimeType)
                || "rtf".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        byte[] raw = input.readAllBytes();
        String header = new String(raw, 0, Math.min(raw.length, 4096), StandardCharsets.ISO_8859_1);
        boolean cyrillicCodepage = header.contains("\\fcharset204") || header.contains("\\ansicpg1251");

        String text;
        try {
            RTFEditorKit kit = new RTFEditorKit();
            DefaultStyledDocument document = new DefaultStyledDocument();
            kit.read(new ByteArrayInputStream(raw), document, 0);
            text = document.getText(0, document.getLength());
        } catch (Exception e) {
            throw new IOException("Failed to parse RTF: " + e.getMessage(), e);
        }

        // RTFEditorKit maps \'XX byte literals as Latin-1 regardless of the declared code
        // page, so Cyrillic books with \fcharset204 come out mojibake. Bytes live in
        // 0x80-0xFF; chars from backslash-u escapes are real unicode and stay untouched.
        if (cyrillicCodepage) {
            text = remapLatin1ToCp1251(text);
            return new TextContent(text, List.of(new ExtractionWarning("RTF_CP1251_REMAPPED",
                    "Cyrillic text remapped from Latin-1 to windows-1251 (RTF fcharset204)")));
        }
        return DocumentTextReader.TextContent.of(text);
    }

    private static String remapLatin1ToCp1251(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x80 && c <= 0xFF) {
                out.append(cp1251Table[c]);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    private static final char[] cp1251Table = buildCp1251Table();

    private static char[] buildCp1251Table() {
        char[] table = new char[256];
        for (int b = 0x80; b <= 0xFF; b++) {
            table[b] = new String(new byte[]{(byte) b}, WINDOWS_1251).charAt(0);
        }
        return table;
    }
}
