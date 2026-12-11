package com.app.files.entity;

import com.app.platform.core.entity.OwnedEntity;
import com.app.platform.core.entity.Hierarchical;
import com.app.platform.core.id.IdGeneration;
import com.app.platform.core.id.strategy.IdStrategy;
import com.app.platform.core.query.Filterable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Data
@IdGeneration(IdStrategy.STRING)
@Table(name = "folder_entity")
public class FolderEntity extends OwnedEntity<String> implements Hierarchical {

    @Column(nullable = false)
    private String name;

    @Filterable
    @Column(name = "parent_id")
    private String parentId;

    @Enumerated(EnumType.STRING)
    private VisibilityType visibility;

    @Filterable
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private SourceEntity source;
}
