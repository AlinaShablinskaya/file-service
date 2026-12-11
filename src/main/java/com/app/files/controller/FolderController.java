package com.app.files.controller;

import com.app.files.dto.FolderDto;
import com.app.files.entity.FolderEntity;
import com.app.platform.core.controller.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/file_service/folder")
public class FolderController implements AbstractCreateController<FolderDto, FolderEntity, String>,
        AbstractUpdateController<FolderDto, FolderEntity, String>,
        AbstractGetByIdController<FolderDto, FolderEntity, String>,
        AbstractListController<FolderDto, FolderEntity, String>,
        AbstractQueryController<FolderDto, FolderEntity, String>,
        AbstractTreeController<FolderDto, FolderEntity, String>,
        AbstractDeleteController<FolderDto, FolderEntity, String> {
}
