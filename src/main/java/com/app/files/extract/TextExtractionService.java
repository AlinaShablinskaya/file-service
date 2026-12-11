package com.app.files.extract;

import com.app.files.dto.TextExtractionResponse;
import com.app.files.entity.FileCategory;
import com.app.files.entity.FileEntity;
import com.app.files.entity.FileStatus;
import com.app.files.entity.SourceEntity;
import com.app.files.entity.VisibilityType;
import com.app.files.processing.FileProcessor;
import com.app.files.processing.FileProcessorResolver;
import com.app.files.repository.FileRepository;
import com.app.files.service.FileService;
import com.app.files.service.SourceService;
import com.app.files.storage.LocalStorageProvider;
import com.app.platform.core.validation.ValidationException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class TextExtractionService {

    public enum Format {
        TXT("txt", "text/plain"),
        JSON("json", "application/json");

        private final String extension;
        private final String mimeType;

        Format(String extension, String mimeType) {
            this.extension = extension;
            this.mimeType = mimeType;
        }

        public String extension() {
            return extension;
        }

        public String mimeType() {
            return mimeType;
        }

        public static Format parse(String value) {
            if (value == null || value.isBlank()) {
                return TXT;
            }
            try {
                return Format.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new ValidationException(Map.of("format", List.of(
                        "Unknown format: " + value + " (expected txt or json)")));
            }
        }
    }

    public record LineOptions(String title, String author, String lang, String type,
                              String source, Integer year, List<String> fields) {
    }

    public static final String DOCUMENT_SCHEMA = "fs.extracted-text/1";

    private static final int PREVIEW_CHARS = 2000;
    private static final int HEAD_SIZE = 262;

    private final FileService fileService;
    private final FileRepository fileRepository;
    private final SourceService sourceService;
    private final LocalStorageProvider storageProvider;
    private final FileProcessorResolver processorResolver;
    private final TextReaderResolver textReaderResolver;
    private final SpellCheckerService spellCheckerService;

    private static final ObjectMapper JSON = new ObjectMapper();

    public TextExtractionService(FileService fileService,
                                 FileRepository fileRepository,
                                 SourceService sourceService,
                                 LocalStorageProvider storageProvider,
                                 FileProcessorResolver processorResolver,
                                 TextReaderResolver textReaderResolver,
                                 SpellCheckerService spellCheckerService) {
        this.fileService = fileService;
        this.fileRepository = fileRepository;
        this.sourceService = sourceService;
        this.storageProvider = storageProvider;
        this.processorResolver = processorResolver;
        this.textReaderResolver = textReaderResolver;
        this.spellCheckerService = spellCheckerService;
    }

    public TextExtractionResponse extract(MultipartFile file, String sourceName, Format format,
                                          boolean force, boolean spellCheck, LineOptions options) {
        Origin origin = originOf(file);

        FileEntity existing = findArtifact(origin.sha256(), format);
        if (existing != null && !force) {
            return responseOf(existing);
        }
        if (existing != null) {
            storageProvider.delete(existing.getPath());
            fileRepository.delete(existing);
        }

        ExtractedText extracted = extractText(file, origin, spellCheck);
        ObjectNode meta = buildMeta(origin, extracted);
        byte[] artifactBytes = format == Format.JSON
                ? buildLine(extracted, options).toString().getBytes(StandardCharsets.UTF_8)
                : extracted.text().getBytes(StandardCharsets.UTF_8);
        FileEntity saved = saveArtifact(origin, format, meta, artifactBytes, sourceName);
        return response(origin, extracted, saved);
    }

    public void stampFields(String path, LineOptions options) {
        FileEntity artifact = fileService.byPath(path);
        if (!"json".equals(artifact.getExtension())) {
            throw new ValidationException(Map.of("file", List.of("Stamp is only supported for json artifacts: " + path)));
        }
        try {
            ObjectNode line = (ObjectNode) JSON.readTree(
                    new String(storageProvider.read(artifact.getPath()).readAllBytes(), StandardCharsets.UTF_8));
            putLineNullable(line, "title", options.title());
            putLineNullable(line, "author", options.author());
            putLineNullable(line, "lang", options.lang());
            putLineNullable(line, "type", options.type());
            putLineNullable(line, "source", options.source());
            if (options.year() == null) {
                line.putNull("year");
            } else {
                line.put("year", options.year());
            }
            byte[] bytes = line.toString().getBytes(StandardCharsets.UTF_8);
            storageProvider.store(artifact.getPath(), new ByteArrayInputStream(bytes));
            artifact.setSize((long) bytes.length);
            artifact.setChecksumSha256(sha256Of(bytes));
            fileRepository.save(artifact);
        } catch (IOException e) {
            throw new ValidationException(Map.of("file", List.of("Failed to stamp artifact " + path)));
        }
    }

    private Origin originOf(MultipartFile file) {
        String mimeType = file.getContentType();
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        FileProcessor processor = processorResolver.byMimeType(mimeType);
        processor.validate(originalName, mimeType, file.getSize(), readHead(file));
        return new Origin(originalName, mimeType, extensionOf(originalName),
                file.getSize(), sha256Of(readAll(file)));
    }

    private ExtractedText extractText(MultipartFile file, Origin origin, boolean spellCheck) {
        DocumentTextReader reader = textReaderResolver.byFormat(origin.mimeType(), origin.extension());
        String text;
        List<ExtractionWarning> warnings;
        try (InputStream in = file.getInputStream()) {
            DocumentTextReader.TextContent content = reader.read(in);
            text = normalize(content.text());
            warnings = new ArrayList<>(content.warnings());
        } catch (IOException e) {
            throw new ValidationException(Map.of("file", List.of("Failed to extract text: " + e.getMessage())));
        }
        if (text.isEmpty()) {
            warnings.add(new ExtractionWarning("EMPTY_TEXT", "Extracted text is empty"));
        }
        SpellCheckerService.SpellResult spell = null;
        if (spellCheck && !text.isEmpty()) {
            spell = spellCheckerService.check(text);
            if (spell.rate() > 0.5) {
                warnings.add(new ExtractionWarning("SPELL_LANGUAGE_SUSPECT",
                        "Unknown-word rate above 50% - unsupported language suspected"));
            }
        }
        return new ExtractedText(text, sha256Of(text.getBytes(StandardCharsets.UTF_8)), preview(text),
                warnings, spell);
    }

    private ObjectNode buildMeta(Origin origin, ExtractedText extracted) {
        ObjectNode meta = JSON.createObjectNode();
        meta.put("schema", DOCUMENT_SCHEMA);
        ObjectNode originNode = meta.putObject("origin");
        originNode.put("name", origin.name());
        originNode.put("mime", origin.mimeType());
        originNode.put("size", origin.size());
        originNode.put("sha256", origin.sha256());
        meta.put("chars", extracted.chars());
        meta.put("textSha256", extracted.sha256());
        ArrayNode warningNodes = meta.putArray("warnings");
        for (ExtractionWarning warning : extracted.warnings()) {
            ObjectNode node = warningNodes.addObject();
            node.put("code", warning.code());
            node.put("message", warning.message());
        }
        meta.put("extractedAt", LocalDateTime.now().toString());
        meta.put("textPreview", extracted.preview());
        if (extracted.spell() != null) {
            SpellCheckerService.SpellResult spell = extracted.spell();
            ObjectNode spellNode = meta.putObject("spell");
            spellNode.put("rate", spell.rate());
            spellNode.put("words", spell.words());
            spellNode.put("unknown", spell.unknown());
            spellNode.put("unknownUnique", spell.unknownUnique());
            ArrayNode sampleNodes = spellNode.putArray("sample");
            for (SpellCheckerService.WordFrequency frequency : spell.sample()) {
                ObjectNode node = sampleNodes.addObject();
                node.put("word", frequency.word());
                node.put("count", frequency.count());
            }
            ArrayNode dictionaryNodes = spellNode.putArray("dictionaries");
            spell.dictionaries().forEach(dictionaryNodes::add);
            spellNode.put("checkedAt", spell.checkedAt().toString());
        }
        return meta;
    }

    private ObjectNode buildLine(ExtractedText extracted, LineOptions options) {
        ObjectNode line = JSON.createObjectNode();
        putLineNullable(line, "type", options.type());
        putLineNullable(line, "title", options.title());
        putLineNullable(line, "author", options.author());
        putLineNullable(line, "lang", options.lang());
        line.put("text", extracted.text());
        if (extracted.spell() == null) {
            line.putNull("spell_rate");
        } else {
            line.put("spell_rate", extracted.spell().rate());
        }
        line.put("sha256", extracted.sha256());
        putLineNullable(line, "source", options.source());
        if (options.year() == null) {
            line.putNull("year");
        } else {
            line.put("year", options.year());
        }
        line.put("converted", LocalDate.now().toString());
        line.putNull("meta");
        return filterLine(line, options.fields());
    }

    private ObjectNode filterLine(ObjectNode line, List<String> fields) {
        if (fields == null || fields.isEmpty()) {
            return line;
        }
        ObjectNode filtered = JSON.createObjectNode();
        for (String field : fields) {
            if (line.has(field)) {
                filtered.set(field, line.get(field));
            }
        }
        return filtered;
    }

    private static void putLineNullable(ObjectNode line, String field, String value) {
        if (value == null || value.isBlank()) {
            line.putNull(field);
        } else {
            line.put(field, value);
        }
    }

    private FileEntity saveArtifact(Origin origin, Format format, ObjectNode meta, byte[] bytes, String sourceName) {
        String path = UUID.randomUUID() + "." + format.extension();
        StoredBlob blob = store(bytes, path);

        SourceEntity source = sourceService.findByName(sourceName);
        FileEntity artifact = new FileEntity();
        artifact.setPath(path);
        artifact.setOriginalName(baseName(origin.name()) + "." + format.extension());
        artifact.setMimeType(format.mimeType());
        artifact.setExtension(format.extension());
        artifact.setSize(blob.size());
        artifact.setChecksumSha256(blob.checksum());
        artifact.setStatus(FileStatus.CONFIRMED);
        artifact.setVisibility(VisibilityType.PRIVATE);
        artifact.setCategory(FileCategory.DOCUMENT);
        artifact.setSource(source);
        artifact.setFolder(source.getRootFolder());
        artifact.setCurrentVersionNumber(1);
        artifact.setOriginSha256(origin.sha256());
        artifact.setExtractMeta(meta.toString());
        return fileService.create(artifact);
    }

    private static TextExtractionResponse response(Origin origin, ExtractedText extracted, FileEntity saved) {
        return new TextExtractionResponse(
                new TextExtractionResponse.Origin(origin.name(), origin.mimeType(),
                        origin.size(), origin.sha256()),
                new TextExtractionResponse.Artifact(saved.getId(), saved.getPath(),
                        saved.getOriginalName(), saved.getSize(), saved.getChecksumSha256()),
                new TextExtractionResponse.Metrics(extracted.chars(),
                        spellMetric(extracted.spell()), extracted.warnings()),
                extracted.preview());
    }

    private static TextExtractionResponse.SpellMetric spellMetric(SpellCheckerService.SpellResult spell) {
        if (spell == null) {
            return null;
        }
        List<TextExtractionResponse.WordCount> sample = spell.sample().stream()
                .map(frequency -> new TextExtractionResponse.WordCount(
                        frequency.word(), frequency.count()))
                .toList();
        return new TextExtractionResponse.SpellMetric(spell.rate(), spell.words(), spell.unknown(),
                spell.unknownUnique(), sample, spell.dictionaries(), spell.checkedAt().toString());
    }

    private TextExtractionResponse responseOf(FileEntity artifact) {
        try {
            JsonNode meta = JSON.readTree(artifact.getExtractMeta());
            JsonNode origin = meta.path("origin");
            List<ExtractionWarning> warnings = new ArrayList<>();
            for (JsonNode warning : meta.path("warnings")) {
                warnings.add(new ExtractionWarning(
                        warning.path("code").asText(), warning.path("message").asText()));
            }
            TextExtractionResponse.SpellMetric spell = null;
            JsonNode spellNode = meta.path("spell");
            if (!spellNode.isMissingNode()) {
                List<TextExtractionResponse.WordCount> sample = new ArrayList<>();
                for (JsonNode word : spellNode.path("sample")) {
                    sample.add(new TextExtractionResponse.WordCount(
                            word.path("word").asText(), word.path("count").asLong()));
                }
                List<String> dictionaries = new ArrayList<>();
                for (JsonNode id : spellNode.path("dictionaries")) {
                    dictionaries.add(id.asText());
                }
                spell = new TextExtractionResponse.SpellMetric(
                        spellNode.path("rate").asDouble(),
                        spellNode.path("words").asLong(),
                        spellNode.path("unknown").asLong(),
                        spellNode.path("unknownUnique").asLong(),
                        sample, dictionaries, spellNode.path("checkedAt").asText());
            }
            return new TextExtractionResponse(
                    new TextExtractionResponse.Origin(
                            origin.path("name").asText(),
                            origin.path("mime").asText(),
                            origin.path("size").asLong(),
                            origin.path("sha256").asText()),
                    new TextExtractionResponse.Artifact(artifact.getId(), artifact.getPath(),
                            artifact.getOriginalName(), artifact.getSize(), artifact.getChecksumSha256()),
                    new TextExtractionResponse.Metrics(meta.path("chars").asLong(), spell, warnings),
                    meta.path("textPreview").asText());
        } catch (IOException e) {
            throw new IllegalStateException("Corrupted extract meta of file " + artifact.getId(), e);
        }
    }

    private FileEntity findArtifact(String originSha256, Format format) {
        for (FileEntity candidate : fileRepository.findByOriginSha256(originSha256)) {
            if (format.extension().equals(candidate.getExtension()) && candidate.getExtractMeta() != null) {
                return candidate;
            }
        }
        return null;
    }

    static String normalize(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
    }

    private static String preview(String text) {
        return text.length() > PREVIEW_CHARS ? text.substring(0, PREVIEW_CHARS) : text;
    }

    private StoredBlob store(byte[] bytes, String path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            DigestInputStream digestStream = new DigestInputStream(new ByteArrayInputStream(bytes), digest);
            long size = storageProvider.store(path, digestStream);
            return new StoredBlob(size, HexFormat.of().formatHex(digest.digest()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] readAll(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read upload", e);
        }
    }

    private static byte[] readHead(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return in.readNBytes(HEAD_SIZE);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read upload head", e);
        }
    }

    private static String sha256Of(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 || dot == name.length() - 1 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String baseName(String name) {
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? name : name.substring(0, dot);
    }

    private record Origin(String name, String mimeType, String extension, long size, String sha256) {
    }

    private record ExtractedText(String text, String sha256, String preview,
                                 List<ExtractionWarning> warnings,
                                 SpellCheckerService.SpellResult spell) {

        long chars() {
            return text.length();
        }
    }

    private record StoredBlob(long size, String checksum) {
    }
}
