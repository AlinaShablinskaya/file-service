package com.app.files.processing;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.storage.LocalStorageProvider;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.properties.manager.PropertyManager;
import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.Tag;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@Order(1)
public class ImageFileProcessor extends FileProcessor {

    private static final int PREVIEW_MAX_SIZE = 512;

    private static final double PREVIEW_QUALITY = 0.75;

    private final LocalStorageProvider storageProvider;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ImageFileProcessor(PropertyManager propertyManager,
                              UploadSecurityPolicy uploadSecurityPolicy,
                              LocalStorageProvider storageProvider) {
        super(propertyManager, uploadSecurityPolicy);
        this.storageProvider = storageProvider;
    }

    @Override
    public FileCategory category() {
        return FileCategory.IMAGE;
    }

    @Override
    public boolean supports(String mimeType) {
        return mimeType != null && mimeType.startsWith("image/");
    }

    @Override
    protected void doProcess(FileEntity file, Path bytes) {
        try {
            BufferedImage image = ImageIO.read(bytes.toFile());
            if (image != null) {
                file.setWidth(image.getWidth());
                file.setHeight(image.getHeight());
            }
            makePreview(file, bytes);
            readExif(file, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void makePreview(FileEntity file, Path bytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Thumbnails.of(bytes.toFile())
                .size(PREVIEW_MAX_SIZE, PREVIEW_MAX_SIZE)
                .outputFormat("jpg")
                .outputQuality(PREVIEW_QUALITY)
                .toOutputStream(out);

        String previewPath = stem(file.getPath()) + "_preview.jpg";
        storageProvider.store(previewPath, new ByteArrayInputStream(out.toByteArray()));
        file.setPreviewPath(previewPath);
    }

    private void readExif(FileEntity file, Path bytes) throws IOException {
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(bytes.toFile());
            Map<String, Map<String, String>> exif = new LinkedHashMap<>();
            for (Directory directory : metadata.getDirectories()) {
                Map<String, String> fields = new LinkedHashMap<>();
                for (Tag tag : directory.getTags()) {
                    fields.put(tag.getTagName(), tag.getDescription());
                }
                if (!fields.isEmpty()) {
                    exif.put(directory.getName(), fields);
                }
            }
            if (!exif.isEmpty()) {
                file.setExif(objectMapper.writeValueAsString(exif));
            }
        } catch (Exception e) {
            log.warn("Exif extraction failed for {}: {}", file.getPath(), e.getMessage());
        }
    }

    private static String stem(String path) {
        int dot = path.lastIndexOf('.');
        return dot < 0 ? path : path.substring(0, dot);
    }

    @Override
    protected long maxSizeBytesDefault() {
        return 20971520L;
    }

    @Override
    protected boolean versioningEnabledDefault() {
        return true;
    }
}
