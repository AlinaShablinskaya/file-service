package com.app.files.extract;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public interface DocumentTextReader {

    boolean supports(String mimeType, String extension);

    TextContent read(InputStream input) throws IOException;

    record TextContent(String text, List<ExtractionWarning> warnings) {

        public static TextContent of(String text) {
            return new TextContent(text, List.of());
        }
    }
}
