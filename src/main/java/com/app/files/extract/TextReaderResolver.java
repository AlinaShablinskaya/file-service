package com.app.files.extract;

import com.app.platform.core.validation.ValidationException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class TextReaderResolver {

    private final List<DocumentTextReader> readers;

    public TextReaderResolver(List<DocumentTextReader> readers) {
        this.readers = readers;
    }

    public DocumentTextReader byFormat(String mimeType, String extension) {
        String normalized = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        for (DocumentTextReader reader : readers) {
            if (reader.supports(mimeType, normalized)) {
                return reader;
            }
        }
        throw new ValidationException(Map.of("file", List.of(
                "Text extraction is not supported for mime type: " + mimeType)));
    }
}
