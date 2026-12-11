package com.app.files.controller;

import com.app.files.dto.FileAccessDto;
import com.app.files.entity.FileAccessEntity;
import com.app.platform.core.controller.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/file_service/access")
public class FileAccessController implements AbstractCreateController<FileAccessDto, FileAccessEntity, String>,
        AbstractUpdateController<FileAccessDto, FileAccessEntity, String>,
        AbstractGetByIdController<FileAccessDto, FileAccessEntity, String>,
        AbstractListController<FileAccessDto, FileAccessEntity, String>,
        AbstractQueryController<FileAccessDto, FileAccessEntity, String>,
        AbstractDeleteController<FileAccessDto, FileAccessEntity, String> {
}
