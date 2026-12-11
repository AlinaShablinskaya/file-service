package com.app.files.extract;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class HtmlTextReader implements DocumentTextReader {

    @Override
    public boolean supports(String mimeType, String extension) {
        return "text/html".equals(mimeType)
                || "html".equals(extension)
                || "htm".equals(extension);
    }

    @Override
    public TextContent read(InputStream input) throws IOException {
        try {
            // charset=null lets jsoup detect encoding from BOM and <meta charset>
            return DocumentTextReader.TextContent.of(
                    HtmlTextWalker.text(Jsoup.parse(input, null, "").body()));
        } catch (IOException e) {
            throw new IOException("Failed to parse HTML: " + e.getMessage(), e);
        }
    }
}
