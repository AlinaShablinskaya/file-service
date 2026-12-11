package com.app.files.processing;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.exception.FileSizeException;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.properties.manager.PropertyManager;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.util.Locale;

@Slf4j
public abstract class FileProcessor {

    public static final String MAX_SIZE_PROPERTY = "app.storage.max-size-bytes";

    public static final String VERSIONING_PROPERTY = "app.storage.versions-enabled";

    protected static final long DEFAULT_MAX_SIZE = 52428800L;

    protected final PropertyManager propertyManager;

    protected final UploadSecurityPolicy uploadSecurityPolicy;

    protected FileProcessor(PropertyManager propertyManager, UploadSecurityPolicy uploadSecurityPolicy) {
        this.propertyManager = propertyManager;
        this.uploadSecurityPolicy = uploadSecurityPolicy;
    }

    public abstract FileCategory category();

    public abstract boolean supports(String mimeType);

    public final void validate(String originalName, String mimeType, long size, byte[] head) {
        uploadSecurityPolicy.check(originalName, mimeType, head);
        if (size > maxSizeBytes()) {
            throw new FileSizeException("File exceeds size limit " + maxSizeBytes());
        }
    }

    public final void process(FileEntity file, Path bytes) {
        try {
            doProcess(file, bytes);
        } catch (Exception e) {
            log.warn("Processing failed for file {}: {}", file.getPath(), e.getMessage());
        }
    }

    protected abstract void doProcess(FileEntity file, Path bytes);

    protected long maxSizeBytes() {
        return propertyManager.getLong(
                MAX_SIZE_PROPERTY + "." + category().name().toLowerCase(Locale.ROOT),
                maxSizeBytesDefault());
    }

    protected long maxSizeBytesDefault() {
        return DEFAULT_MAX_SIZE;
    }

    public boolean isVersioningEnabled() {
        return propertyManager.getBoolean(
                VERSIONING_PROPERTY + "." + category().name().toLowerCase(Locale.ROOT),
                versioningEnabledDefault());
    }

    protected boolean versioningEnabledDefault() {
        return false;
    }
}
