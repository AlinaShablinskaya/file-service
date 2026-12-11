package com.app.files.dto;

import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.mapper.EntityRef;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileVersionDto extends BaseDto<String> {

    @EntityRef
    private String fileId;

    private Integer versionNumber;

    private String originalName;

    private String mimeType;

    private Long size;

    private String checksumSha256;

    private LocalDateTime createdAt;
}
