package com.app.files.processing;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.properties.manager.PropertyManager;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@Order(3)
public class AudioFileProcessor extends FileProcessor {

    public AudioFileProcessor(PropertyManager propertyManager, UploadSecurityPolicy uploadSecurityPolicy) {
        super(propertyManager, uploadSecurityPolicy);
    }

    @Override
    public FileCategory category() {
        return FileCategory.AUDIO;
    }

    @Override
    public boolean supports(String mimeType) {
        return mimeType != null && mimeType.startsWith("audio/");
    }

    @Override
    protected void doProcess(FileEntity file, Path bytes) {
    }
}
