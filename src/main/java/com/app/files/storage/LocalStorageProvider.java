package com.app.files.storage;

import com.app.platform.properties.manager.PropertyManager;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Component
public class LocalStorageProvider {

    public static final String STORAGE_DIR_PROPERTY = "app.storage.dir";

    private static final String DEFAULT_DIR = "data/files";

    private final PropertyManager propertyManager;

    public LocalStorageProvider(PropertyManager propertyManager) {
        this.propertyManager = propertyManager;
    }

    public Path baseDir() {
        return Path.of(propertyManager.get(STORAGE_DIR_PROPERTY, String.class, DEFAULT_DIR));
    }

    public long store(String path, InputStream data) {
        try {
            Path target = resolve(path);
            Files.createDirectories(target.getParent());
            Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
            return Files.size(target);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to store file " + path, e);
        }
    }

    public InputStream read(String path) {
        try {
            return Files.newInputStream(resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read file " + path, e);
        }
    }

    public boolean exists(String path) {
        return Files.exists(resolve(path));
    }

    public void delete(String path) {
        try {
            Files.deleteIfExists(resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to delete file " + path, e);
        }
    }

    public Path pathOf(String path) {
        return baseDir().resolve(path.substring(0, 2)).resolve(path);
    }

    private Path resolve(String path) {
        return pathOf(path);
    }
}
