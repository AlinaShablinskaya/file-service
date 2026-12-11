package com.app.files.entity;

import com.app.platform.core.entity.OwnedEntity;
import com.app.platform.core.id.IdGeneration;
import com.app.platform.core.id.strategy.IdStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@IdGeneration(IdStrategy.STRING)
public class FileVersionEntity extends OwnedEntity<String> {

    @ManyToOne
    @JoinColumn(name = "file_id", nullable = false)
    private FileEntity file;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(nullable = false)
    private String path;

    private String originalName;

    private String mimeType;

    private Long size;

    @Column(name = "checksum_sha256")
    private String checksumSha256;
}
