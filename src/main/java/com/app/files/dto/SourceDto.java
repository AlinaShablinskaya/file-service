package com.app.files.dto;

import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.mapper.EntityRef;
import com.app.platform.core.validation.constraints.NotBlank;
import com.app.platform.core.validation.constraints.Size;
import com.app.platform.core.validation.constraints.Unique;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SourceDto extends BaseDto<String> {

    @Unique
    @NotBlank
    @Size(max = 255)
    private String name;

    @EntityRef
    private String rootFolderId;

    private LocalDateTime createdAt;
}
