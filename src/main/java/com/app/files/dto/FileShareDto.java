package com.app.files.dto;

import com.app.files.entity.PermissionType;
import com.app.files.entity.ShareType;
import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.mapper.EntityRef;
import com.app.platform.core.validation.constraints.Future;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileShareDto extends BaseDto<String> {

    @EntityRef
    private String fileId;

    private ShareType type;

    private PermissionType permission;

    private String subjectRef;

    @Future
    private LocalDateTime expiresAt;

    private Long maxUses;

    private Long useCount;

    private Boolean revoked;

    private String token;

    private LocalDateTime createdAt;
}
