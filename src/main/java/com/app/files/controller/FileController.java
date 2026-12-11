package com.app.files.controller;

import com.app.files.dto.ExtractOptions;
import com.app.files.dto.FileContent;
import com.app.files.dto.FileDto;
import com.app.files.dto.FileVersionDto;
import com.app.files.dto.StampFieldsRequest;
import com.app.files.dto.TextExtractionResponse;
import com.app.files.entity.FileEntity;
import com.app.files.entity.VisibilityType;
import com.app.files.extract.TextExtractionService;
import com.app.files.service.FileService;
import com.app.files.service.FileVersionService;
import com.app.platform.core.controller.*;
import com.app.platform.core.mapper.MapperEngine;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/file_service/file")
public class FileController implements
        AbstractQueryController<FileDto, FileEntity, String>,
        AbstractGetByIdController<FileDto, FileEntity, String>,
        AbstractDeleteController<FileDto, FileEntity, String> {

    private final FileService fileService;
    private final FileVersionService fileVersionService;
    private final TextExtractionService textExtractionService;
    private final MapperEngine mapper;

    public FileController(FileService fileService,
                          FileVersionService fileVersionService,
                          TextExtractionService textExtractionService,
                          MapperEngine mapper) {
        this.fileService = fileService;
        this.fileVersionService = fileVersionService;
        this.textExtractionService = textExtractionService;
        this.mapper = mapper;
    }

    @PostMapping("/extract-text")
    public TextExtractionResponse extractText(@RequestPart("file") MultipartFile file,
                                              @RequestParam("source") String source,
                                              @RequestPart(value = "options", required = false) ExtractOptions options) {
        ExtractOptions opts = options == null ? new ExtractOptions(null, null, null, null, null, null, null, null, null, null)
                : options;
        TextExtractionService.LineOptions lineOptions = new TextExtractionService.LineOptions(
                opts.title(), opts.author(), opts.lang(), opts.type(), opts.source(), opts.year(), opts.fields());
        return textExtractionService.extract(file, source,
                TextExtractionService.Format.parse(opts.format()), opts.forceOrDefault(),
                opts.spellCheckOrDefault(), lineOptions);
    }

    @PostMapping("/stamp-fields")
    public void stampFields(@RequestBody StampFieldsRequest request) {
        TextExtractionService.LineOptions options = new TextExtractionService.LineOptions(
                request.title(), request.author(), request.lang(), request.type(),
                request.source(), request.year(), null);
        textExtractionService.stampFields(request.path(), options);
    }

    @PostMapping("/upload")
    public FileDto upload(@RequestParam("file") MultipartFile file,
                          @RequestParam("source") String source,
                          @RequestParam(value = "folderId", required = false) String folderId,
                          @RequestParam(value = "visibility", required = false) VisibilityType visibility) {
        return fileService.upload(file, source, folderId, visibility);
    }

    @GetMapping("/content/{path}")
    public ResponseEntity<InputStreamResource> content(@PathVariable String path) {
        FileContent content = fileService.contentByPath(path);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mimeType()))
                .contentLength(content.size())
                .body(new InputStreamResource(content.data()));
    }

    @GetMapping("/extract-meta/{path}")
    public ResponseEntity<String> extractMeta(@PathVariable String path) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(fileService.extractMetaByPath(path));
    }

    @GetMapping("/preview/{path}")
    public ResponseEntity<InputStreamResource> preview(@PathVariable String path) {
        FileContent content = fileService.previewByPath(path);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mimeType()))
                .body(new InputStreamResource(content.data()));
    }

    @PostMapping("/batch")
    public Map<String, FileContent> batch(@RequestBody List<String> paths) {
        return fileService.batch(paths);
    }

    @PostMapping("/{id}/version")
    public FileDto uploadVersion(@PathVariable String id, @RequestParam("file") MultipartFile file) {
        return fileService.uploadVersion(id, file);
    }

    @GetMapping("/{id}/versions")
    public List<FileVersionDto> versions(@PathVariable String id) {
        return fileVersionService.history(id).stream()
                .map(version -> mapper.toDto(version, FileVersionDto.class))
                .toList();
    }

    @PostMapping("/{id}/version/{versionNumber}/restore")
    public FileDto restoreVersion(@PathVariable String id, @PathVariable Integer versionNumber) {
        return fileService.restoreVersion(id, versionNumber);
    }

    @DeleteMapping("/{id}/version/{versionNumber}")
    public void deleteVersion(@PathVariable String id, @PathVariable Integer versionNumber) {
        fileService.deleteVersion(id, versionNumber);
    }
}
