package com.app.files.processing;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.properties.manager.PropertyManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@Order(2)
public class VideoFileProcessor extends FileProcessor {

    public VideoFileProcessor(PropertyManager propertyManager, UploadSecurityPolicy uploadSecurityPolicy) {
        super(propertyManager, uploadSecurityPolicy);
    }

    @Override
    public FileCategory category() {
        return FileCategory.VIDEO;
    }

    @Override
    public boolean supports(String mimeType) {
        return mimeType != null && mimeType.startsWith("video/");
    }

    @Override
    protected void doProcess(FileEntity file, Path bytes) {
    }

    @Override
    protected long maxSizeBytesDefault() {
        return 2147483648L;
    }
}
