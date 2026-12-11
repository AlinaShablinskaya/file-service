# File Service

A standalone file-storage microservice from a personal AI workbench platform.
It manages uploads, folder hierarchies, file versioning, and fine-grained
access control, and turns documents into clean text artifacts with quality
metrics that downstream LLM features consume.

## Features

### Storage & access control
- Folder hierarchy and file management (REST CRUD)
- File versioning: per-category policies, retention limits, restore and
  delete of versions
- Per-file access-control entries with a subject/permission model
- Shareable links with revocation
- Upload security: strict type allow-list and per-category size limits
- Orphan cleanup: scheduled janitor plus a manual cleanup endpoint

### Text extraction (`POST /file/extract-text`)
- Supported formats: DOC, DOCX, PDF, EPUB, FB2, RTF, HTML, plain text
- Output: plain text or a JSON artifact with metadata (title, author,
  language, type, source, year), SHA-256, size, and conversion date
- Optional spell check as a quality metric
- Character-set auto-detection, including a per-character CP1251 remap
  for legacy Cyrillic RTF
- Metadata restamping on a stored artifact without touching the extracted
  text (`POST /file/stamp-fields`)

### Spell-check quality metric
- Hunspell dictionaries (ru_RU, en_US) loaded through Lucene analysis
- Per-document error rate, top-20 unrecognized words, and
  unsupported-language detection
- Dictionaries pinned to an upstream commit; the version is reported in
  API responses (`ru_RU@4f1df64`, `en_US@4f1df64`)

### Media processing
- Image thumbnails
- EXIF / metadata extraction

### Infrastructure
- Kafka-driven attachment events for asynchronous processing
- PostgreSQL schema managed by Flyway migrations
- Docker / docker-compose setup

## API overview

All endpoints live under `/api/v1/file_service` and require a JWT issued by
the platform auth service.

| Endpoint | Description |
|---|---|
| `POST /file/upload` | Upload a file (`source`, optional `folderId`, `visibility`; type allow-list and size limits) |
| `GET /file/content/{path}` | Stream stored file content |
| `GET /file/preview/{path}` | Image thumbnail |
| `GET /file/extract-meta/{path}` | Stored extraction artifact (JSON) |
| `POST /file/extract-text` | Extract text from an uploaded document: plain text or JSON artifact, optional spell check, `format` / `force` / `fields` / metadata options |
| `POST /file/stamp-fields` | Update metadata on a stored artifact |
| `POST /file/batch` | Fetch content for a batch of paths |
| `POST /file/{id}/version` | Upload a new version |
| `GET /file/{id}/versions` | List versions |
| `POST /file/{id}/version/{n}/restore` | Restore a version |
| `DELETE /file/{id}/version/{n}` | Delete a version |
| `POST /storage/cleanup-orphans` | Remove storage entries with no DB record |
| `/folder`, `/source`, `/access`, `/share` | CRUD endpoints; shares also support `POST /share/revoke/{id}` |

## Tech stack

Java 24 · Spring Boot 4 (Spring MVC) · PostgreSQL + Flyway · Kafka · Gradle

Apache POI (DOC/DOCX) · Apache PDFBox (PDF) · jsoup (HTML/EPUB) ·
Lucene + Hunspell (spell check) · Thumbnailator (thumbnails) ·
metadata-extractor (EXIF) · juniversalchardet (charset detection)

## Configuration

All configuration is environment-driven — see `application.yml`:

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/file_service` | PostgreSQL connection |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka bootstrap servers |
| `FILE_SERVICE_STORAGE_DIR` | `./data/files` | Storage root |
| `FILE_SERVICE_JWT_SECRET` | — (required) | JWT signing key |
| `FILE_SERVICE_MAX_SIZE_IMAGE` | 20 MB | Upload limit, images |
| `FILE_SERVICE_MAX_SIZE_VIDEO` | 2 GB | Upload limit, video |
| `FILE_SERVICE_MAX_SIZE_AUDIO` | 500 MB | Upload limit, audio |
| `FILE_SERVICE_MAX_SIZE_DOCUMENT` | 100 MB | Upload limit, documents |
| `FILE_SERVICE_MAX_SIZE_ARCHIVE` | 500 MB | Upload limit, archives |
| `FILE_SERVICE_MAX_VERSIONS` | 10 | Versions per file |
| `FILE_SERVICE_VERSION_TTL_DAYS` | 90 | Version retention |
| `FILE_SERVICE_PENDING_TTL_DAYS` | 3 | Pending upload retention |
| `FILE_SERVICE_CLEANUP_CRON` | `0 0 3 * * *` | Cleanup schedule |

## Data model

Six tables managed by Flyway migrations (`src/main/resources/db/migration`):
`source_entity`, `folder_entity`, `file_entity`, `file_version_entity`,
`file_access_entity`, `file_share_entity`.

## Dictionary attribution

Hunspell dictionaries come from
[LibreOffice/dictionaries](https://github.com/LibreOffice/dictionaries),
pinned to commit `4f1df64` (2026-10-29):

| File | SHA-256 |
|---|---|
| `ru_RU.dic` | `838ce7d4af78e211e9bafe4bf7e3d6a2c420591136cb738ec6648f8fdf6524cd7` |
| `ru_RU.aff` | `f6047416a0204adbecf3a451b874ec8a97ee37e2cbc714466ef04d8dbcc0d6fc` |
| `en_US.dic` | `f0b1a234bd178bdd01875b2a392a9647f888b8fe879f79c52aae62c2759b3647` |
| `en_US.aff` | `e746c882dd6f303c2c46e7452804b9201115a6942cfeb15f18f8edf772d2e24e` |
