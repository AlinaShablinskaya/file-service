package com.app.files.repository;

import com.app.files.entity.FileShareEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FileShareRepository extends JpaBaseRepository<FileShareEntity, String> {

    Optional<FileShareEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update FileShareEntity s set s.useCount = s.useCount + 1 " +
            "where s.id = :id and (s.maxUses is null or s.useCount < s.maxUses)")
    int tryConsume(@Param("id") String id);
}
