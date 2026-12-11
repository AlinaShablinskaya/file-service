package com.app.files.controller;

import com.app.files.scheduler.StorageCleanerScheduler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/file_service/storage")
public class StorageController {

    private final StorageCleanerScheduler storageCleanerScheduler;

    public StorageController(StorageCleanerScheduler storageCleanerScheduler) {
        this.storageCleanerScheduler = storageCleanerScheduler;
    }

    @PostMapping("/cleanup-orphans")
    public Map<String, Integer> cleanupOrphans() {
        return Map.of("removed", storageCleanerScheduler.deleteOrphanBytes());
    }
}
