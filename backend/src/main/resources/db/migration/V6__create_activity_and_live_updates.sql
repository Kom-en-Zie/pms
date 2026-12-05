-- =====================================================================================
-- History, live updates, notifications and links to external systems.
-- =====================================================================================

-- Human-readable history ("Anna moved this task to Klaar"), shown in the task timeline next to
-- the comments. `type` is open-ended (e.g. 'task.created', 'task.stage_changed') so new kinds of
-- activity don't need a migration.
create table activity (
    id          uuid        not null default uuidv7(),
    occurred_at timestamptz not null default now(),
    actor_id    uuid,
    space_id    uuid        not null,
    list_id     uuid,
    task_id     uuid,
    type        text        not null,
    data        jsonb       not null default '{}',
    constraint pk_activity primary key (id),
    constraint fk_activity_actor foreign key (actor_id) references app_user (id) on delete set null,
    constraint fk_activity_space foreign key (space_id) references space (id) on delete cascade,
    constraint fk_activity_list foreign key (list_id) references task_list (id) on delete cascade,
    constraint fk_activity_task foreign key (task_id) references task (id) on delete cascade,
    constraint ck_activity_type check (type ~ '^[a-z][a-z0-9_.]*$')
);

create index ix_activity_task on activity (task_id, occurred_at) where task_id is not null;
create index ix_activity_list on activity (list_id, occurred_at) where list_id is not null;
create index ix_activity_space on activity (space_id, occurred_at);

-- Feed of every visible data change, pushed to clients over the WebSocket
-- (docs/adr/0011-live-updates-over-websockets.md). `seq` only increases, so a client that was
-- offline can ask for everything after the last `seq` it saw. Old rows are pruned.
-- Audience: users who can view `space_id`; or only `user_id`; or everyone if both are null.
-- No foreign keys on purpose: the feed must outlive the rows it describes (DELETED events).
create table change_event (
    seq         bigint generated always as identity,
    occurred_at timestamptz not null default now(),
    actor_id    uuid,
    space_id    uuid,
    user_id     uuid,
    entity_type text        not null,
    entity_id   uuid        not null,
    operation   text        not null,
    data        jsonb,
    constraint pk_change_event primary key (seq),
    constraint ck_change_event_operation check (operation in ('CREATED', 'UPDATED', 'DELETED'))
);

create index ix_change_event_occurred_at on change_event (occurred_at);

create table notification (
    id          uuid        not null default uuidv7(),
    user_id     uuid        not null,
    type        text        not null,
    actor_id    uuid,
    space_id    uuid,
    task_id     uuid,
    data        jsonb       not null default '{}',
    created_at  timestamptz not null default now(),
    read_at     timestamptz,
    constraint pk_notification primary key (id),
    constraint fk_notification_user foreign key (user_id) references app_user (id) on delete cascade,
    constraint fk_notification_actor foreign key (actor_id) references app_user (id) on delete set null,
    constraint fk_notification_space foreign key (space_id) references space (id) on delete cascade,
    constraint fk_notification_task foreign key (task_id) references task (id) on delete cascade,
    constraint ck_notification_type check (type ~ '^[a-z][a-z0-9_.]*$')
);

create index ix_notification_user on notification (user_id, created_at desc);
create index ix_notification_user_unread on notification (user_id) where read_at is null;

-- A list or task linked to something outside PMS, e.g. the Planning Center Services plan or
-- Calendar event a project is for.
create table external_link (
    id          uuid        not null default uuidv7(),
    provider    text        not null,
    kind        text        not null,
    external_id text,
    url         text,
    title       text,
    list_id     uuid,
    task_id     uuid,
    created_at  timestamptz not null default now(),
    created_by  uuid,
    constraint pk_external_link primary key (id),
    constraint fk_external_link_list foreign key (list_id) references task_list (id) on delete cascade,
    constraint fk_external_link_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_external_link_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint ck_external_link_owner check (num_nonnulls(list_id, task_id) = 1),
    constraint ck_external_link_provider check (provider in ('PLANNING_CENTER', 'WEB')),
    constraint ck_external_link_target check (num_nonnulls(external_id, url) >= 1)
);

create index ix_external_link_list on external_link (list_id) where list_id is not null;
create index ix_external_link_task on external_link (task_id) where task_id is not null;
