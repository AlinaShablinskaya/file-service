package com.app.files.dto;

import com.app.files.entity.AccessTargetType;
import com.app.files.entity.PermissionType;
import com.app.files.entity.SubjectType;
import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.validation.constraints.Future;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileAccessDto extends BaseDto<String> {

    private AccessTargetType targetType;

    private String targetId;

    private SubjectType subjectType;

    private String subjectRef;

    private PermissionType permission;

    @Future
    private LocalDateTime expiresAt;

    private LocalDateTime createdAt;
}
