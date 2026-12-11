package com.app.files.dto;

import com.app.files.entity.VisibilityType;
import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.mapper.EntityRef;
import com.app.platform.core.validation.constraints.NotBlank;
import com.app.platform.core.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FolderDto extends BaseDto<String> {

    @NotBlank
    @Size(max = 255)
    private String name;

    private String parentId;

    private VisibilityType visibility;

    @EntityRef
    private String sourceId;

    private LocalDateTime createdAt;
}
