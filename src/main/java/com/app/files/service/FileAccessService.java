package com.app.files.service;

import com.app.files.dto.FileAccessDto;
import com.app.files.entity.AccessTargetType;
import com.app.files.entity.FileAccessEntity;
import com.app.files.repository.FileAccessRepository;
import com.app.platform.core.context.EntityModule;
import com.app.platform.core.service.AbstractCrudService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@EntityModule(entity = FileAccessEntity.class, dto = FileAccessDto.class, repository = FileAccessRepository.class)
public class FileAccessService extends AbstractCrudService<FileAccessEntity, FileAccessDto, String> {

    public List<FileAccessEntity> findByTarget(AccessTargetType type, String targetId) {
        return ((FileAccessRepository) repository()).findByTarget(type, targetId);
    }
}
