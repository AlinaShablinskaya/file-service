package com.app.files.entity;

import com.app.platform.core.entity.OwnedEntity;
import com.app.platform.core.id.IdGeneration;
import com.app.platform.core.id.strategy.IdStrategy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Data
@IdGeneration(IdStrategy.STRING)
public class FileAccessEntity extends OwnedEntity<String> {

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false)
    private AccessTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private String targetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", nullable = false)
    private SubjectType subjectType;

    @Column(name = "subject_ref", nullable = false)
    private String subjectRef;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PermissionType permission;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
}
