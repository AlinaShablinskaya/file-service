package com.app.files.entity;

import com.app.platform.core.entity.AuditableEntity;
import com.app.platform.core.id.IdGeneration;
import com.app.platform.core.id.strategy.IdStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Entity
@Data
@IdGeneration(IdStrategy.STRING)
public class SourceEntity extends AuditableEntity<String> {

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "root_folder_id")
    private FolderEntity rootFolder;
}
