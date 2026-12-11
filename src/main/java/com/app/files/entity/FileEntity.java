package com.app.files.entity;

import com.app.platform.core.entity.OwnedEntity;
import com.app.platform.core.query.Filterable;
import com.app.platform.core.id.IdGeneration;
import com.app.platform.core.id.strategy.IdStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Data
@IdGeneration(IdStrategy.STRING)
public class FileEntity extends OwnedEntity<String> {

    @Column(nullable = false, unique = true)
    @Filterable
    private String path;

    @Column(nullable = false)
    private String originalName;

    @Column(nullable = false)
    private String mimeType;

    private String extension;

    @Column(nullable = false)
    private Long size;

    @Column(name = "checksum_sha256")
    private String checksumSha256;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Filterable
    private FileStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Filterable
    private VisibilityType visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Filterable
    private FileCategory category;

    @ManyToOne
    @JoinColumn(name = "source_id")
    private SourceEntity source;

    @ManyToOne
    @JoinColumn(name = "folder_id")
    private FolderEntity folder;

    @Column(name = "current_version_number")
    private Integer currentVersionNumber;

    @Column(name = "preview_path")
    private String previewPath;

    private Integer width;

    private Integer height;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String exif;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String extractMeta;

    @Column(name = "origin_sha256")
    private String originSha256;
}
