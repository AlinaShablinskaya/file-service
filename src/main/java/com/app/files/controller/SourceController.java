package com.app.files.controller;

import com.app.files.dto.SourceDto;
import com.app.files.entity.SourceEntity;
import com.app.platform.core.controller.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/file_service/source")
public class SourceController implements AbstractCreateController<SourceDto, SourceEntity, String>,
        AbstractUpdateController<SourceDto, SourceEntity, String>,
        AbstractGetByIdController<SourceDto, SourceEntity, String>,
        AbstractListController<SourceDto, SourceEntity, String>,
        AbstractQueryController<SourceDto, SourceEntity, String>,
        AbstractDeleteController<SourceDto, SourceEntity, String> {
}
