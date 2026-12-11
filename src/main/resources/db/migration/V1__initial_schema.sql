CREATE TABLE source_entity (
    id             varchar(36) NOT NULL,
    created_at     timestamp,
    updated_at     timestamp,
    name           varchar(255) NOT NULL,
    root_folder_id varchar(36),
    CONSTRAINT pk_source_entity PRIMARY KEY (id),
    CONSTRAINT uq_source_name UNIQUE (name)
);

CREATE TABLE folder_entity (
    id          varchar(36) NOT NULL,
    created_at  timestamp,
    updated_at  timestamp,
    created_by  varchar(36),
    name        varchar(255) NOT NULL,
    parent_id   varchar(36),
    visibility  varchar(16),
    source_id   varchar(36),
    CONSTRAINT pk_folder_entity PRIMARY KEY (id),
    CONSTRAINT uq_folder_parent_name UNIQUE (parent_id, name),
    CONSTRAINT fk_folder_parent FOREIGN KEY (parent_id) REFERENCES folder_entity (id),
    CONSTRAINT fk_folder_source FOREIGN KEY (source_id) REFERENCES source_entity (id)
);

CREATE TABLE file_entity (
    id              varchar(36) NOT NULL,
    created_at      timestamp,
    updated_at      timestamp,
    created_by      varchar(36),
    path            varchar(512) NOT NULL,
    original_name   varchar(512) NOT NULL,
    mime_type       varchar(255) NOT NULL,
    extension       varchar(32),
    size            bigint NOT NULL,
    checksum_sha256 varchar(64),
    status          varchar(16) NOT NULL,
    visibility      varchar(16) NOT NULL,
    category        varchar(16) NOT NULL,
    source_id       varchar(36),
    folder_id       varchar(36),
    current_version_number integer,
    preview_path    varchar(512),
    width           integer,
    height          integer,
    exif            jsonb,
    extract_meta    jsonb,
    origin_sha256   varchar(64),
    CONSTRAINT pk_file_entity PRIMARY KEY (id),
    CONSTRAINT uq_file_path UNIQUE (path),
    CONSTRAINT fk_file_source FOREIGN KEY (source_id) REFERENCES source_entity (id),
    CONSTRAINT fk_file_folder FOREIGN KEY (folder_id) REFERENCES folder_entity (id)
);

CREATE INDEX idx_file_status_created ON file_entity (status, created_at);
CREATE INDEX idx_file_folder ON file_entity (folder_id);
CREATE INDEX idx_file_origin_sha256 ON file_entity (origin_sha256);

CREATE TABLE file_version_entity (
    id              varchar(36) NOT NULL,
    created_at      timestamp,
    updated_at      timestamp,
    created_by      varchar(36),
    file_id         varchar(36) NOT NULL,
    version_number  integer NOT NULL,
    path            varchar(512) NOT NULL,
    original_name   varchar(512),
    mime_type       varchar(255),
    size            bigint,
    checksum_sha256 varchar(64),
    CONSTRAINT pk_file_version_entity PRIMARY KEY (id),
    CONSTRAINT uq_file_version UNIQUE (file_id, version_number),
    CONSTRAINT fk_file_version_file FOREIGN KEY (file_id) REFERENCES file_entity (id)
);

CREATE TABLE file_access_entity (
    id           varchar(36) NOT NULL,
    created_at   timestamp,
    updated_at   timestamp,
    created_by   varchar(36),
    target_type  varchar(16) NOT NULL,
    target_id    varchar(36) NOT NULL,
    subject_type varchar(16) NOT NULL,
    subject_ref  varchar(255) NOT NULL,
    permission   varchar(16) NOT NULL,
    expires_at   timestamp,
    CONSTRAINT pk_file_access_entity PRIMARY KEY (id),
    CONSTRAINT uq_file_access UNIQUE (target_type, target_id, subject_type, subject_ref, permission)
);

CREATE INDEX idx_file_access_target ON file_access_entity (target_type, target_id);
CREATE INDEX idx_file_access_subject ON file_access_entity (subject_type, subject_ref);

CREATE TABLE file_share_entity (
    id          varchar(36) NOT NULL,
    created_at  timestamp,
    updated_at  timestamp,
    created_by  varchar(36),
    file_id     varchar(36) NOT NULL,
    type        varchar(16) NOT NULL,
    token_hash  varchar(64) NOT NULL,
    permission  varchar(16) NOT NULL,
    subject_ref varchar(255),
    expires_at  timestamp,
    max_uses    bigint,
    use_count   bigint NOT NULL DEFAULT 0,
    revoked     boolean NOT NULL DEFAULT false,
    CONSTRAINT pk_file_share_entity PRIMARY KEY (id),
    CONSTRAINT uq_file_share_token UNIQUE (token_hash),
    CONSTRAINT fk_file_share_file FOREIGN KEY (file_id) REFERENCES file_entity (id)
);

ALTER TABLE source_entity
    ADD CONSTRAINT fk_source_root_folder FOREIGN KEY (root_folder_id) REFERENCES folder_entity (id);
