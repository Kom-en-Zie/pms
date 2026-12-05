-- =====================================================================================
-- Comments and attachments.
-- Rich text (task descriptions, RICH_TEXT properties, comments) is AsciiDoc. Files are referenced
-- from AsciiDoc as `attachment:<uuid>` (docs/adr/0012-asciidoc-rich-text-and-attachment-references.md).
-- =====================================================================================

create table comment (
    id                uuid        not null default uuidv7(),
    task_id           uuid        not null,
    -- Reply to another comment of the same task (one thread level is shown in the UI).
    parent_comment_id uuid,
    author_id         uuid,
    -- AsciiDoc
    body              text        not null,
    created_at        timestamptz not null default now(),
    edited_at         timestamptz,
    deleted_at        timestamptz,
    version           bigint      not null default 0,
    constraint pk_comment primary key (id),
    constraint fk_comment_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_comment_parent foreign key (parent_comment_id) references comment (id) on delete cascade,
    constraint fk_comment_author foreign key (author_id) references app_user (id) on delete set null,
    constraint ck_comment_body check (length(body) <= 100000)
);

create index ix_comment_task on comment (task_id, created_at);

-- An uploaded file. The bytes live in a storage backend (a Docker volume for now); this row holds
-- the metadata. `space_id` is where it was uploaded and is used for access checks.
create table attachment (
    id              uuid        not null default uuidv7(),
    space_id        uuid        not null,
    file_name       text        not null,
    content_type    text        not null,
    size_bytes      bigint      not null,
    -- Hex SHA-256 of the content: integrity checks and de-duplication.
    checksum_sha256 text        not null,
    storage_backend text        not null default 'LOCAL',
    storage_key     text        not null,
    image_width     integer,
    image_height    integer,
    uploaded_by     uuid,
    created_at      timestamptz not null default now(),
    deleted_at      timestamptz,
    constraint pk_attachment primary key (id),
    constraint fk_attachment_space foreign key (space_id) references space (id) on delete restrict,
    constraint fk_attachment_uploaded_by foreign key (uploaded_by) references app_user (id) on delete set null,
    constraint uq_attachment_storage unique (storage_backend, storage_key),
    constraint ck_attachment_size check (size_bytes >= 0),
    constraint ck_attachment_checksum check (checksum_sha256 ~ '^[0-9a-f]{64}$'),
    constraint ck_attachment_storage_backend check (storage_backend in ('LOCAL', 'S3')),
    constraint ck_attachment_file_name check (length(btrim(file_name)) between 1 and 255)
);

create index ix_attachment_space on attachment (space_id);

-- The "Bijlagen" section of a task: every attachment the task uses, and where it is used.
-- The backend rewrites these rows whenever a description, comment or property value changes, so
-- `select ... where task_id = ?` is all it takes to list a task's attachments.
create table task_attachment (
    id            uuid        not null default uuidv7(),
    task_id       uuid        not null,
    attachment_id uuid        not null,
    source        text        not null,
    comment_id    uuid,
    property_id   uuid,
    created_at    timestamptz not null default now(),
    constraint pk_task_attachment primary key (id),
    constraint fk_task_attachment_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_task_attachment_attachment foreign key (attachment_id) references attachment (id) on delete cascade,
    constraint fk_task_attachment_comment foreign key (comment_id) references comment (id) on delete cascade,
    constraint fk_task_attachment_property foreign key (property_id) references property_definition (id) on delete cascade,
    constraint ck_task_attachment_source check (source in ('UPLOAD', 'DESCRIPTION', 'COMMENT', 'PROPERTY')),
    constraint ck_task_attachment_comment check ((source = 'COMMENT') = (comment_id is not null)),
    constraint ck_task_attachment_property check ((source = 'PROPERTY') = (property_id is not null)),
    constraint uq_task_attachment unique nulls not distinct (task_id, attachment_id, source, comment_id, property_id)
);

create index ix_task_attachment_task on task_attachment (task_id);
create index ix_task_attachment_attachment on task_attachment (attachment_id);
create index ix_task_attachment_comment on task_attachment (comment_id) where comment_id is not null;
