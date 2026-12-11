package com.app.files.service;

import com.app.files.dto.SourceDto;
import com.app.files.entity.FolderEntity;
import com.app.files.entity.SourceEntity;
import com.app.files.entity.VisibilityType;
import com.app.files.repository.SourceRepository;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.exception.ItemNotFoundException;
import com.app.platform.core.service.AbstractCrudService;
import org.springframework.stereotype.Service;

@Service
@EntityModule(entity = SourceEntity.class, dto = SourceDto.class, repository = SourceRepository.class)
public class SourceService extends AbstractCrudService<SourceEntity, SourceDto, String> {

    private final FolderService folderService;

    public SourceService(FolderService folderService) {
        this.folderService = folderService;
    }

    public SourceEntity findByName(String name) {
        return ((SourceRepository) repository()).findByName(name)
                .orElseThrow(() -> new ItemNotFoundException("Unknown source " + name));
    }

    @Override
    protected void afterCreate(SourceEntity source) {
        FolderEntity root = new FolderEntity();
        root.setName(source.getName());
        root.setParentId(null);
        root.setVisibility(VisibilityType.PRIVATE);
        root.setSource(source);
        FolderEntity saved = folderService.create(root);

        source.setRootFolder(saved);
        repository().save(source);
    }

    @Override
    protected void preDelete(SourceEntity source) {
        ((SourceRepository) repository()).cascadeDelete(source.getId());
    }
}
