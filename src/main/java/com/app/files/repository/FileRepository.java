package com.app.files.repository;

import com.app.files.entity.FileEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FileRepository extends JpaBaseRepository<FileEntity, String> {

    Optional<FileEntity> findByPath(String path);

    boolean existsByPath(String path);

    boolean existsByPreviewPath(String previewPath);

    List<FileEntity> findByOriginSha256(String originSha256);

    @Query("select f from FileEntity f where f.status = 'PENDING' and f.createdAt < :cutoff")
    Slice<FileEntity> findUnconfirmedBefore(@Param("cutoff") LocalDateTime cutoff, Pageable pageable);
}
