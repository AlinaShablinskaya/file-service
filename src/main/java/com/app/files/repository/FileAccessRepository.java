package com.app.files.repository;

import com.app.files.entity.AccessTargetType;
import com.app.files.entity.FileAccessEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FileAccessRepository extends JpaBaseRepository<FileAccessEntity, String> {

    @Query("select a from FileAccessEntity a where a.targetType = :type and a.targetId = :targetId")
    List<FileAccessEntity> findByTarget(@Param("type") AccessTargetType type, @Param("targetId") String targetId);
}
