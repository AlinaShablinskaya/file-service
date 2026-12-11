package com.app.files.repository;

import com.app.files.entity.SourceEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SourceRepository extends JpaBaseRepository<SourceEntity, String> {

    Optional<SourceEntity> findByName(String name);

    @Procedure(procedureName = "delete_source_cascade")
    void cascadeDelete(@Param("sourceId") String sourceId);
}
