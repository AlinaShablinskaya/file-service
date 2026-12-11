package com.app.files.service;

import com.app.files.dto.FileVersionDto;
import com.app.files.entity.FileEntity;
import com.app.files.entity.FileVersionEntity;
import com.app.files.repository.FileVersionRepository;
import com.app.files.storage.LocalStorageProvider;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.query.criteria.SearchCriteria;
import com.app.platform.core.service.AbstractCrudService;
import com.app.platform.properties.manager.PropertyManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@EntityModule(entity = FileVersionEntity.class, dto = FileVersionDto.class, repository = FileVersionRepository.class)
public class FileVersionService extends AbstractCrudService<FileVersionEntity, FileVersionDto, String> {

    public static final String MAX_VERSIONS_PROPERTY = "app.storage.max-versions-per-file";
    public static final String VERSION_TTL_PROPERTY = "app.storage.version-ttl-days";

    private static final int UNLIMITED = -1;

    private static final int BATCH_SIZE = 500;

    private final PropertyManager propertyManager;

    private final LocalStorageProvider storageProvider;

    public FileVersionService(PropertyManager propertyManager, LocalStorageProvider storageProvider) {
        this.propertyManager = propertyManager;
        this.storageProvider = storageProvider;
    }

    @Override
    protected void preDelete(FileVersionEntity version) {
        storageProvider.delete(version.getPath());
    }

    @Override
    protected SearchCriteria globalSpec() {
        return SearchCriteria.all();
    }

    public FileVersionEntity snapshot(FileEntity file) {
        FileVersionRepository versions = (FileVersionRepository) repository();
        FileVersionEntity version = new FileVersionEntity();
        version.setFile(file);
        version.setVersionNumber(versions.findMaxVersion(file.getId()) + 1);
        version.setPath(file.getPath());
        version.setOriginalName(file.getOriginalName());
        version.setMimeType(file.getMimeType());
        version.setSize(file.getSize());
        version.setChecksumSha256(file.getChecksumSha256());
        return create(version);
    }

    public List<FileVersionEntity> history(String fileId) {
        return ((FileVersionRepository) repository()).findByFileIdOrderByVersionNumberDesc(fileId);
    }

    public Optional<FileVersionEntity> findVersion(String fileId, Integer versionNumber) {
        return ((FileVersionRepository) repository()).findVersion(fileId, versionNumber);
    }

    public void trimToLimit(String fileId, Integer currentVersionNumber) {
        int limit = propertyManager.getLong(MAX_VERSIONS_PROPERTY, 10L).intValue();
        if (limit == UNLIMITED) {
            return;
        }
        List<FileVersionEntity> versions = ((FileVersionRepository) repository())
                .findByFileIdOrderByVersionNumberDesc(fileId);
        for (int i = limit; i < versions.size(); i++) {
            FileVersionEntity version = versions.get(i);
            if (version.getVersionNumber().equals(currentVersionNumber)) {
                continue;
            }
            delete(version.getId());
        }
    }

    public int ttlDays() {
        return propertyManager.getLong(VERSION_TTL_PROPERTY, 90L).intValue();
    }

    public int deleteExpired() {
        int ttl = ttlDays();
        if (ttl < 0) {
            return 0;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(ttl);
        int removed = 0;
        Slice<FileVersionEntity> slice = ((FileVersionRepository) repository())
                .findExpired(cutoff, PageRequest.of(0, BATCH_SIZE));
        while (slice.hasContent()) {
            for (FileVersionEntity version : slice.getContent()) {
                delete(version.getId());
                removed++;
            }
            if (!slice.hasNext()) {
                break;
            }
            slice = ((FileVersionRepository) repository())
                    .findExpired(cutoff, PageRequest.of(0, BATCH_SIZE));
        }
        return removed;
    }

    public boolean isPathInUse(String path) {
        return ((FileVersionRepository) repository()).existsByPath(path);
    }
}
