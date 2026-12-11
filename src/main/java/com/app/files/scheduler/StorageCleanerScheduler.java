package com.app.files.scheduler;

import com.app.files.service.FileService;
import com.app.files.service.FileVersionService;
import com.app.files.storage.LocalStorageProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

@Slf4j
@Component
public class StorageCleanerScheduler {

    private final FileService fileService;
    private final FileVersionService fileVersionService;
    private final LocalStorageProvider storageProvider;

    public StorageCleanerScheduler(FileService fileService,
                                   FileVersionService fileVersionService,
                                   LocalStorageProvider storageProvider) {
        this.fileService = fileService;
        this.fileVersionService = fileVersionService;
        this.storageProvider = storageProvider;
    }

    @Scheduled(cron = "${app.storage.cleanup-cron:0 0 3 * * *}")
    public void dailyCleanup() {
        int unconfirmed = fileService.deleteUnconfirmed();
        int versions = fileVersionService.deleteExpired();
        log.info("Daily cleanup: removed {} unconfirmed files, {} expired versions", unconfirmed, versions);
    }

    public int deleteOrphanBytes() {
        Path baseDir = storageProvider.baseDir();
        if (!Files.isDirectory(baseDir)) {
            return 0;
        }
        AtomicInteger removed = new AtomicInteger();
        try (Stream<Path> files = Files.walk(baseDir, 2)) {
            files.filter(Files::isRegularFile).forEach(file -> {
                String path = file.getFileName().toString();
                if (!fileService.isPathInUse(path) && !fileVersionService.isPathInUse(path)) {
                    storageProvider.delete(path);
                    removed.incrementAndGet();
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to sweep storage directory", e);
        }
        return removed.get();
    }
}
