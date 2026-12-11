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
@Order(5)
public class ArchiveFileProcessor extends FileProcessor {

    static final Set<String> ARCHIVE_MIME_TYPES = Set.of(
            "application/zip",
            "application/x-zip-compressed",
            "application/x-7z-compressed",
            "application/x-rar-compressed",
            "application/vnd.rar",
            "application/x-tar",
            "application/gzip",
            "application/x-bzip2",
            "application/x-xz");

    public ArchiveFileProcessor(PropertyManager propertyManager, UploadSecurityPolicy uploadSecurityPolicy) {
        super(propertyManager, uploadSecurityPolicy);
    }

    @Override
    public FileCategory category() {
        return FileCategory.ARCHIVE;
    }

    @Override
    public boolean supports(String mimeType) {
        return ARCHIVE_MIME_TYPES.contains(mimeType);
    }

    @Override
    protected void doProcess(FileEntity file, Path bytes) {
    }
}
