package com.app.files.repository;

import com.app.files.entity.FileVersionEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FileVersionRepository extends JpaBaseRepository<FileVersionEntity, String> {

    List<FileVersionEntity> findByFileIdOrderByVersionNumberDesc(String fileId);

    boolean existsByPath(String path);

    @Query("select v from FileVersionEntity v where v.file.id = :fileId and v.versionNumber = :versionNumber")
    Optional<FileVersionEntity> findVersion(@Param("fileId") String fileId, @Param("versionNumber") Integer versionNumber);

    @Query("select coalesce(max(v.versionNumber), 0) from FileVersionEntity v where v.file.id = :fileId")
    Integer findMaxVersion(@Param("fileId") String fileId);

    @Query("select v from FileVersionEntity v where v.createdAt < :cutoff and v.versionNumber <> v.file.currentVersionNumber")
    Slice<FileVersionEntity> findExpired(@Param("cutoff") LocalDateTime cutoff, Pageable pageable);
}
