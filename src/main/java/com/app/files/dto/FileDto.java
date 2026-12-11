package com.app.files.dto;

import com.app.files.entity.FileCategory;
import com.app.files.entity.FileStatus;
import com.app.files.entity.VisibilityType;
import com.app.platform.core.dto.BaseDto;
import com.app.platform.core.mapper.EntityRef;
import com.app.platform.core.mapper.Unmapped;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FileDto extends BaseDto<String> {

    private String path;

    private String originalName;

    private String mimeType;

    private String extension;

    private Long size;

    private String checksumSha256;

    private FileStatus status;

    private VisibilityType visibility;

    private FileCategory category;

    @EntityRef
    private String sourceId;

    @EntityRef
    private String folderId;

    @Unmapped
    private String contentUrl;

    private String previewPath;

    private Integer width;

    private Integer height;

    private String exif;

    private LocalDateTime createdAt;
}
