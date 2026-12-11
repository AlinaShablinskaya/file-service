package com.app.files.processing;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.properties.manager.PropertyManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Set;

@Component
@Order(4)
public class DocumentFileProcessor extends FileProcessor {

    static final Set<String> DOCUMENT_MIME_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.ms-excel",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/vnd.oasis.opendocument.text",
            "application/vnd.oasis.opendocument.spreadsheet",
            "application/vnd.oasis.opendocument.presentation",
            "text/plain",
            "text/markdown",
            "text/csv",
            "text/html",
            "application/rtf",
            "application/json",
            "application/xml",
            "application/epub+zip",
            "application/fictionbook+xml",
            "application/x-fictionbook+xml");

    public DocumentFileProcessor(PropertyManager propertyManager, UploadSecurityPolicy uploadSecurityPolicy) {
        super(propertyManager, uploadSecurityPolicy);
    }

    @Override
    public FileCategory category() {
        return FileCategory.DOCUMENT;
    }

    @Override
    public boolean supports(String mimeType) {
        return DOCUMENT_MIME_TYPES.contains(mimeType);
    }

    @Override
    protected void doProcess(FileEntity file, Path bytes) {
    }

    @Override
    protected boolean versioningEnabledDefault() {
        return true;
    }
}
