package com.app.files.processing;

import com.app.files.validation.FileTypeRegistry;
import com.app.platform.core.validation.ValidationException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class FileProcessorResolver {

    private final List<FileProcessor> processors;
    private final FileTypeRegistry fileTypeRegistry;

    public FileProcessorResolver(List<FileProcessor> processors, FileTypeRegistry fileTypeRegistry) {
        this.processors = processors;
        this.fileTypeRegistry = fileTypeRegistry;
    }

    public FileProcessor byMimeType(String mimeType) {
        String canonical = fileTypeRegistry.normalize(mimeType);
        return processors.stream()
                .filter(p -> p.supports(canonical))
                .findFirst()
                .orElseThrow(() -> new ValidationException(
                        Map.of("file", List.of("Unsupported mime type " + mimeType))));
    }
}
