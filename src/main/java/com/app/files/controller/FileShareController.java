package com.app.files.controller;

import com.app.files.dto.FileShareDto;
import com.app.files.entity.FileShareEntity;
import com.app.files.service.FileShareService;
import com.app.platform.core.controller.*;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/file_service/share")
public class FileShareController implements AbstractCreateController<FileShareDto, FileShareEntity, String>,
        AbstractGetByIdController<FileShareDto, FileShareEntity, String>,
        AbstractListController<FileShareDto, FileShareEntity, String>,
        AbstractQueryController<FileShareDto, FileShareEntity, String>,
        AbstractDeleteController<FileShareDto, FileShareEntity, String> {

    private final FileShareService fileShareService;

    public FileShareController(FileShareService fileShareService) {
        this.fileShareService = fileShareService;
    }

    @PostMapping("/revoke/{id}")
    public void revoke(@PathVariable String id) {
        fileShareService.revoke(id);
    }
}
