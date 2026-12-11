package com.app.files.service;

import com.app.files.dto.FileContent;
import com.app.files.dto.FileDto;
import com.app.files.entity.AccessTargetType;
import com.app.files.entity.FileAccessEntity;
import com.app.files.entity.FileEntity;
import com.app.files.entity.FileStatus;
import com.app.files.entity.FileVersionEntity;
import com.app.files.entity.FolderEntity;
import com.app.files.entity.SourceEntity;
import com.app.files.entity.SubjectType;
import com.app.files.entity.VisibilityType;
import com.app.files.processing.FileProcessor;
import com.app.files.processing.FileProcessorResolver;
import com.app.files.repository.FileRepository;
import com.app.files.storage.LocalStorageProvider;
import com.app.files.validation.UploadSecurityPolicy;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.exception.DataMutationException;
import com.app.platform.core.exception.ItemNotFoundException;
import com.app.platform.core.mapper.MapperEngine;
import com.app.platform.core.query.criteria.SearchCriteria;
import com.app.platform.core.service.AbstractCrudService;
import com.app.platform.core.validation.ValidationException;
import com.app.platform.properties.manager.PropertyManager;
import com.app.platform.security.principal.SecurityUser;
import com.app.platform.security.provider.CurrentUserProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@EntityModule(entity = FileEntity.class, dto = FileDto.class, repository = FileRepository.class)
public class FileService extends AbstractCrudService<FileEntity, FileDto, String> {

    private static final int HEAD_SIZE = 262;

    private static final int BATCH_SIZE = 500;

    public static final String PENDING_TTL_PROPERTY = "app.storage.pending-ttl-days";

    private final FileProcessorResolver processorResolver;
    private final SourceService sourceService;
    private final FolderService folderService;
    private final LocalStorageProvider storageProvider;
    private final UploadSecurityPolicy uploadSecurityPolicy;
    private final CurrentUserProvider currentUserProvider;
    private final FileVersionService fileVersionService;

    public FileService(FileProcessorResolver processorResolver,
                       SourceService sourceService,
                       FolderService folderService,
                       LocalStorageProvider storageProvider,
                       UploadSecurityPolicy uploadSecurityPolicy,
                       CurrentUserProvider currentUserProvider,
                       FileVersionService fileVersionService) {
        this.processorResolver = processorResolver;
        this.sourceService = sourceService;
        this.folderService = folderService;
        this.storageProvider = storageProvider;
        this.uploadSecurityPolicy = uploadSecurityPolicy;
        this.currentUserProvider = currentUserProvider;
        this.fileVersionService = fileVersionService;
    }

    @Override
    protected SearchCriteria globalSpec() {
        SecurityUser user = currentUserProvider.get().orElse(null);
        return SearchCriteria.ofUser(user == null ? null : user.userId())
                .or(SearchCriteria.equal("visibility", VisibilityType.PUBLIC))
                .or(SearchCriteria.join(FileAccessEntity.class, "id", "targetId")
                        .where(SearchCriteria.equal("targetType", AccessTargetType.FILE)
                                .and(subjectsOf(user))
                                .and(SearchCriteria.isNull("expiresAt")
                                        .or(SearchCriteria.greater("expiresAt", LocalDateTime.now())))));
    }

    private SearchCriteria subjectsOf(SecurityUser user) {
        if (user == null) {
            return SearchCriteria.none();
        }
        SearchCriteria criteria = SearchCriteria.equal("subjectType", SubjectType.USER)
                .and(SearchCriteria.equal("subjectRef", user.userId()));
        for (String role : user.roles()) {
            criteria = criteria.or(SearchCriteria.equal("subjectType", SubjectType.ROLE)
                    .and(SearchCriteria.equal("subjectRef", role)));
        }
        return criteria;
    }

    public FileDto upload(MultipartFile file, String sourceName, String folderId, VisibilityType visibility) {
        String mimeType = file.getContentType();
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";

        FileProcessor processor = processorResolver.byMimeType(mimeType);
        processor.validate(originalName, mimeType, file.getSize(), readHead(file));

        SourceEntity source = sourceService.findByName(sourceName);
        FolderEntity folder = resolveFolder(folderId, source);

        String extension = extensionOf(originalName);
        String path = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);

        StoredBlob blob = store(file, path);

        FileEntity entity = new FileEntity();
        entity.setPath(path);
        entity.setOriginalName(originalName);
        entity.setMimeType(mimeType);
        entity.setExtension(extension.isEmpty() ? null : extension);
        entity.setSize(blob.size());
        entity.setChecksumSha256(blob.checksum());
        entity.setStatus(FileStatus.PENDING);
        entity.setVisibility(visibility == null ? VisibilityType.PRIVATE : visibility);
        entity.setCategory(processor.category());
        entity.setSource(source);
        entity.setFolder(folder);
        entity.setCurrentVersionNumber(1);

        processor.process(entity, storageProvider.pathOf(path));

        FileEntity saved = create(entity);
        fileVersionService.snapshot(saved);
        return bean(MapperEngine.class).toDto(saved, FileDto.class);
    }

    public FileDto uploadVersion(String id, MultipartFile file) {
        FileEntity entity = getById(id).orElseThrow(() -> new ItemNotFoundException("Unknown file " + id));

        String mimeType = file.getContentType();
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        FileProcessor processor = processorResolver.byMimeType(mimeType);
        if (processor.category() != entity.getCategory()) {
            throw new ValidationException(Map.of("file", List.of(
                    "Version category does not match file category " + entity.getCategory())));
        }
        if (!processor.isVersioningEnabled()) {
            throw new ValidationException(Map.of("file", List.of(
                    "Versioning is disabled for category " + entity.getCategory())));
        }
        processor.validate(originalName, mimeType, file.getSize(), readHead(file));

        String extension = extensionOf(originalName);
        String path = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);
        StoredBlob blob = store(file, path);

        entity.setPath(path);
        entity.setOriginalName(originalName);
        entity.setMimeType(mimeType);
        entity.setExtension(extension.isEmpty() ? null : extension);
        entity.setSize(blob.size());
        entity.setChecksumSha256(blob.checksum());
        entity.setPreviewPath(null);

        processor.process(entity, storageProvider.pathOf(path));

        FileVersionEntity version = fileVersionService.snapshot(entity);
        entity.setCurrentVersionNumber(version.getVersionNumber());
        repository().save(entity);
        fileVersionService.trimToLimit(entity.getId(), version.getVersionNumber());
        return bean(MapperEngine.class).toDto(entity, FileDto.class);
    }

    public FileDto restoreVersion(String id, Integer versionNumber) {
        FileEntity entity = getById(id).orElseThrow(() -> new ItemNotFoundException("Unknown file " + id));
        FileVersionEntity version = fileVersionService.findVersion(id, versionNumber)
                .orElseThrow(() -> new ItemNotFoundException("Unknown version " + versionNumber));

        entity.setPath(version.getPath());
        entity.setOriginalName(version.getOriginalName());
        entity.setMimeType(version.getMimeType());
        entity.setSize(version.getSize());
        entity.setChecksumSha256(version.getChecksumSha256());
        entity.setCurrentVersionNumber(versionNumber);
        repository().save(entity);
        return bean(MapperEngine.class).toDto(entity, FileDto.class);
    }

    public void deleteVersion(String id, Integer versionNumber) {
        FileEntity entity = getById(id).orElseThrow(() -> new ItemNotFoundException("Unknown file " + id));
        if (versionNumber.equals(entity.getCurrentVersionNumber())) {
            throw new DataMutationException("Current version cannot be deleted");
        }
        FileVersionEntity version = fileVersionService.findVersion(id, versionNumber)
                .orElseThrow(() -> new ItemNotFoundException("Unknown version " + versionNumber));
        fileVersionService.delete(version.getId());
    }

    @Override
    protected void preDelete(FileEntity file) {
        cleanup(file);
    }

    public boolean confirmByPath(String path) {
        Optional<FileEntity> found = ((FileRepository) repository()).findByPath(path);
        if (found.isEmpty()) {
            return false;
        }
        FileEntity file = found.get();
        file.setStatus(FileStatus.CONFIRMED);
        repository().save(file);
        return true;
    }

    public boolean deleteByPath(String path) {
        Optional<FileEntity> found = ((FileRepository) repository()).findByPath(path);
        if (found.isEmpty()) {
            return false;
        }
        FileEntity file = found.get();
        cleanup(file);
        repository().delete(file);
        return true;
    }

    public int deleteUnconfirmed() {
        long ttlDays = bean(PropertyManager.class).getLong(PENDING_TTL_PROPERTY, 3L);
        LocalDateTime cutoff = LocalDateTime.now().minusDays(ttlDays);
        int removed = 0;
        Slice<FileEntity> slice = ((FileRepository) repository())
                .findUnconfirmedBefore(cutoff, PageRequest.of(0, BATCH_SIZE));
        while (slice.hasContent()) {
            for (FileEntity file : slice.getContent()) {
                cleanup(file);
                repository().delete(file);
                removed++;
            }
            if (!slice.hasNext()) {
                break;
            }
            slice = ((FileRepository) repository())
                    .findUnconfirmedBefore(cutoff, PageRequest.of(0, BATCH_SIZE));
        }
        return removed;
    }

    public boolean isPathInUse(String path) {
        FileRepository files = (FileRepository) repository();
        return files.existsByPath(path) || files.existsByPreviewPath(path);
    }

    private void cleanup(FileEntity file) {
        storageProvider.delete(file.getPath());
        if (file.getPreviewPath() != null) {
            storageProvider.delete(file.getPreviewPath());
        }
        for (FileVersionEntity version : fileVersionService.history(file.getId())) {
            fileVersionService.delete(version.getId());
        }
    }

    public FileEntity byPath(String path) {
        List<FileEntity> found = getAll(SearchCriteria.equal("path", path));
        if (found.isEmpty()) {
            throw new ItemNotFoundException("Unknown file " + path);
        }
        return found.get(0);
    }

    public FileContent contentByPath(String path) {
        FileEntity file = byPath(path);
        return FileContent.ofStream(file.getMimeType(), file.getSize(), storageProvider.read(file.getPath()));
    }

    public String extractMetaByPath(String path) {
        List<FileEntity> found = getAll(SearchCriteria.equal("path", path));
        if (found.isEmpty()) {
            throw new ItemNotFoundException("Unknown file " + path);
        }
        String meta = found.get(0).getExtractMeta();
        if (meta == null) {
            throw new ItemNotFoundException("Extract meta is not available for " + path);
        }
        return meta;
    }

    public FileContent previewByPath(String path) {
        List<FileEntity> found = getAll(SearchCriteria.equal("path", path));
        if (found.isEmpty()) {
            throw new ItemNotFoundException("Unknown file " + path);
        }
        FileEntity file = found.get(0);
        if (file.getPreviewPath() == null) {
            throw new ItemNotFoundException("Preview is not available for " + path);
        }
        return FileContent.ofStream("image/jpeg", 0, storageProvider.read(file.getPreviewPath()));
    }

    public Map<String, FileContent> batch(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return Map.of();
        }
        List<FileEntity> files = getAll(SearchCriteria.in("path", paths));
        Map<String, FileContent> result = new LinkedHashMap<>();
        for (FileEntity file : files) {
            try (InputStream data = storageProvider.read(file.getPath())) {
                result.put(file.getPath(), FileContent.ofBase64(
                        file.getMimeType(),
                        file.getSize(),
                        Base64.getEncoder().encodeToString(data.readAllBytes()),
                        file.getWidth(),
                        file.getHeight()));
            } catch (IOException e) {
                throw new UncheckedIOException("Failed to read file " + file.getPath(), e);
            }
        }
        return result;
    }

    private FolderEntity resolveFolder(String folderId, SourceEntity source) {
        if (folderId == null || folderId.isBlank()) {
            return source.getRootFolder();
        }
        FolderEntity folder = folderService.getById(folderId).orElseThrow(() -> new ItemNotFoundException("Unknown folder " + folderId));

        if (folder.getSource() == null || !folder.getSource().getId().equals(source.getId())) {
            throw new ValidationException(Map.of("folder", java.util.List.of(
                    "Folder does not belong to source " + source.getName())));
        }

        return folder;
    }

    private byte[] readHead(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(HEAD_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read upload head", e);
        }
    }

    private StoredBlob store(MultipartFile file, String path) {
        try (InputStream in = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            DigestInputStream digestStream = new DigestInputStream(in, digest);
            long size = storageProvider.store(path, digestStream);
            return new StoredBlob(size, HexFormat.of().formatHex(digest.digest()));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read upload", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String extensionOf(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return "";
        }
        return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private record StoredBlob(long size, String checksum) {
    }
}
