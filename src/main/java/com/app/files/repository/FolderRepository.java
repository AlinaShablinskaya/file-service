package com.app.files.repository;

import com.app.files.entity.FolderEntity;
import com.app.platform.postgres.repository.JpaBaseRepository;

public interface FolderRepository extends JpaBaseRepository<FolderEntity, String> {
}
