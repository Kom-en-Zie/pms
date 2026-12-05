-- =====================================================================================
-- Workflows (ordered sets of stages) and property definitions (custom fields).
-- Both are defined on a space and are available in that space and every space below it.
-- =====================================================================================

create table workflow (
    id             uuid             not null default uuidv7(),
    owner_space_id uuid             not null,
    name           text             not null,
    description    text             not null default '',
    position       double precision not null default 0,
    archived_at    timestamptz,
    created_at     timestamptz      not null default now(),
    created_by     uuid,
    updated_at     timestamptz      not null default now(),
    updated_by     uuid,
    version        bigint           not null default 0,
    constraint pk_workflow primary key (id),
    constraint fk_workflow_owner_space foreign key (owner_space_id) references space (id) on delete restrict,
    constraint fk_workflow_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_workflow_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_workflow_name check (length(btrim(name)) between 1 and 200)
);

create index ix_workflow_owner_space on workflow (owner_space_id);
create unique index uq_workflow_name on workflow (owner_space_id, lower(name)) where archived_at is null;

-- A stage of a workflow. The category gives every custom stage a fixed meaning, so PMS knows
-- whether a task is open, being worked on, done or cancelled whatever the stage is called.
create table stage (
    id          uuid             not null default uuidv7(),
    workflow_id uuid             not null,
    name        text             not null,
    category    text             not null,
    color       text,
    position    double precision not null default 0,
    archived_at timestamptz,
    created_at  timestamptz      not null default now(),
    updated_at  timestamptz      not null default now(),
    version     bigint           not null default 0,
    constraint pk_stage primary key (id),
    constraint fk_stage_workflow foreign key (workflow_id) references workflow (id) on delete cascade,
    constraint ck_stage_category check (category in ('NOT_STARTED', 'IN_PROGRESS', 'DONE', 'CANCELLED')),
    constraint ck_stage_name check (length(btrim(name)) between 1 and 100),
    constraint ck_stage_color check (color is null or color ~ '^#[0-9A-Fa-f]{6}$')
);

create index ix_stage_workflow on stage (workflow_id, position);
create unique index uq_stage_name on stage (workflow_id, lower(name)) where archived_at is null;

-- A custom field. `applies_to_all_lists` = shown on every list in the owner space and below
-- (e.g. 'Locatie'); otherwise a list must opt in through list_property (e.g. 'Serienummer').
create table property_definition (
    id                   uuid             not null default uuidv7(),
    owner_space_id       uuid             not null,
    name                 text             not null,
    description          text             not null default '',
    type                 text             not null,
    -- Type-specific options, e.g. {"unit": "EUR", "decimals": 2} or {"maxItems": 1}.
    config               jsonb            not null default '{}',
    applies_to_all_lists boolean          not null default false,
    position             double precision not null default 0,
    archived_at          timestamptz,
    created_at           timestamptz      not null default now(),
    created_by           uuid,
    updated_at           timestamptz      not null default now(),
    updated_by           uuid,
    version              bigint           not null default 0,
    constraint pk_property_definition primary key (id),
    constraint fk_property_definition_owner_space foreign key (owner_space_id) references space (id) on delete restrict,
    constraint fk_property_definition_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_property_definition_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_property_definition_type check (type in (
        'TEXT', 'RICH_TEXT', 'NUMBER', 'CHECKBOX', 'DATE', 'DATE_TIME', 'SELECT', 'MULTI_SELECT',
        'USERS', 'URL', 'EMAIL', 'PHONE', 'ATTACHMENTS')),
    constraint ck_property_definition_name check (length(btrim(name)) between 1 and 200),
    constraint ck_property_definition_config check (jsonb_typeof(config) = 'object')
);

create index ix_property_definition_owner_space on property_definition (owner_space_id);
create unique index uq_property_definition_name on property_definition (owner_space_id, lower(name)) where archived_at is null;

-- The choices of a SELECT or MULTI_SELECT property. Values store the option id, so renaming an
-- option never touches task data.
create table property_option (
    id          uuid             not null default uuidv7(),
    property_id uuid             not null,
    label       text             not null,
    color       text,
    position    double precision not null default 0,
    archived_at timestamptz,
    created_at  timestamptz      not null default now(),
    updated_at  timestamptz      not null default now(),
    constraint pk_property_option primary key (id),
    constraint fk_property_option_property foreign key (property_id) references property_definition (id) on delete cascade,
    constraint ck_property_option_label check (length(btrim(label)) between 1 and 100),
    constraint ck_property_option_color check (color is null or color ~ '^#[0-9A-Fa-f]{6}$')
);

create index ix_property_option_property on property_option (property_id, position);

-- Default workflow, available everywhere because it lives in the GLOBAL space.
insert into workflow (id, owner_space_id, name, description)
values ('00000000-0000-7000-8000-000000000101', '00000000-0000-7000-8000-000000000001', 'Standaard',
        'Standaard workflow voor secties en projecten.');

insert into stage (id, workflow_id, name, category, color, position)
values ('00000000-0000-7000-8000-000000000111', '00000000-0000-7000-8000-000000000101', 'Te doen', 'NOT_STARTED', '#757575', 1),
       ('00000000-0000-7000-8000-000000000112', '00000000-0000-7000-8000-000000000101', 'Bezig', 'IN_PROGRESS', '#1E88E5', 2),
       ('00000000-0000-7000-8000-000000000113', '00000000-0000-7000-8000-000000000101', 'Klaar', 'DONE', '#43A047', 3),
       ('00000000-0000-7000-8000-000000000114', '00000000-0000-7000-8000-000000000101', 'Geannuleerd', 'CANCELLED', '#8D6E63', 4);

insert into space_setting (space_id, key, value)
values ('00000000-0000-7000-8000-000000000001', 'workflow.default', '"00000000-0000-7000-8000-000000000101"');
