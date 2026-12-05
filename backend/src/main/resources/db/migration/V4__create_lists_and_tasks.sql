-- =====================================================================================
-- Lists (sections and projects), tasks and everything that hangs directly off a task.
-- =====================================================================================

-- A list of tasks in a space.
--   SECTION: a permanent category (e.g. 'Reparaties', 'Verbeteringen'). Not bound to a period.
--   PROJECT: work that ends. The period can be known (an event) or open (a renovation).
create table task_list (
    id          uuid             not null default uuidv7(),
    space_id    uuid             not null,
    kind        text             not null,
    name        text             not null,
    description text             not null default '',
    color       text,
    icon        text,
    -- Must be owned by this list's space or one of its ancestors (checked by the backend).
    workflow_id uuid             not null,
    position    double precision not null default 0,
    -- Projects only.
    start_date  date,
    end_date    date,
    status      text             not null default 'ACTIVE',
    closed_at   timestamptz,
    -- Templates are not shown as normal lists; new projects can be created from them.
    is_template boolean          not null default false,
    template_id uuid,
    archived_at timestamptz,
    created_at  timestamptz      not null default now(),
    created_by  uuid,
    updated_at  timestamptz      not null default now(),
    updated_by  uuid,
    version     bigint           not null default 0,
    constraint pk_task_list primary key (id),
    constraint fk_task_list_space foreign key (space_id) references space (id) on delete restrict,
    constraint fk_task_list_workflow foreign key (workflow_id) references workflow (id) on delete restrict,
    constraint fk_task_list_template foreign key (template_id) references task_list (id) on delete set null,
    constraint fk_task_list_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_task_list_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_task_list_kind check (kind in ('SECTION', 'PROJECT')),
    constraint ck_task_list_status check (status in ('ACTIVE', 'ON_HOLD', 'COMPLETED', 'CANCELLED')),
    constraint ck_task_list_section_has_no_period check (
        kind = 'PROJECT' or (start_date is null and end_date is null and status = 'ACTIVE')),
    constraint ck_task_list_period check (start_date is null or end_date is null or end_date >= start_date),
    constraint ck_task_list_closed check ((status in ('COMPLETED', 'CANCELLED')) = (closed_at is not null)),
    constraint ck_task_list_name check (length(btrim(name)) between 1 and 200),
    constraint ck_task_list_color check (color is null or color ~ '^#[0-9A-Fa-f]{6}$')
);

create index ix_task_list_space on task_list (space_id, position);
create index ix_task_list_workflow on task_list (workflow_id);

-- Per-list use of a property: opt in to an optional property, hide an `applies_to_all_lists`
-- property (enabled = false), mark it required, or reorder it.
create table list_property (
    list_id     uuid    not null,
    property_id uuid    not null,
    enabled     boolean not null default true,
    required    boolean not null default false,
    -- Null: use the definition's position.
    position    double precision,
    constraint pk_list_property primary key (list_id, property_id),
    constraint fk_list_property_list foreign key (list_id) references task_list (id) on delete cascade,
    constraint fk_list_property_property foreign key (property_id) references property_definition (id) on delete cascade
);

create index ix_list_property_property on list_property (property_id);

-- Short, human-friendly task numbers (#123) that are unique across PMS.
create sequence task_number_seq;

create table task (
    id              uuid             not null default uuidv7(),
    number          bigint           not null default nextval('task_number_seq'),
    list_id         uuid             not null,
    -- Subtasks live in the same list as their parent (enforced by fk_task_parent).
    parent_task_id  uuid,
    stage_id        uuid             not null,
    title           text             not null,
    description     text             not null default '',
    priority        text,
    start_date      date,
    start_time      time,
    due_date        date,
    due_time        time,
    position        double precision not null default 0,
    -- Reserved for recurring tasks (RFC 5545 RRULE, e.g. 'FREQ=WEEKLY;BYDAY=SU').
    recurrence_rule text,
    completed_at    timestamptz,
    completed_by    uuid,
    archived_at     timestamptz,
    created_at      timestamptz      not null default now(),
    created_by      uuid,
    updated_at      timestamptz      not null default now(),
    updated_by      uuid,
    version         bigint           not null default 0,
    constraint pk_task primary key (id),
    constraint uq_task_number unique (number),
    constraint uq_task_id_list unique (id, list_id),
    constraint fk_task_list foreign key (list_id) references task_list (id) on delete cascade,
    -- Moving a parent to another list moves its whole subtree along (on update cascade).
    constraint fk_task_parent foreign key (parent_task_id, list_id) references task (id, list_id)
        on update cascade on delete cascade,
    constraint fk_task_stage foreign key (stage_id) references stage (id) on delete restrict,
    constraint fk_task_completed_by foreign key (completed_by) references app_user (id) on delete set null,
    constraint fk_task_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_task_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_task_not_own_parent check (parent_task_id <> id),
    constraint ck_task_title check (length(btrim(title)) between 1 and 500),
    constraint ck_task_priority check (priority in ('URGENT', 'HIGH', 'NORMAL', 'LOW')),
    constraint ck_task_start_time check (start_time is null or start_date is not null),
    constraint ck_task_due_time check (due_time is null or due_date is not null)
);

alter sequence task_number_seq owned by task.number;

create index ix_task_list_parent on task (list_id, parent_task_id, position);
create index ix_task_parent on task (parent_task_id) where parent_task_id is not null;
create index ix_task_stage on task (stage_id);
create index ix_task_open_due on task (due_date) where completed_at is null and archived_at is null;

create function task_prevent_cycle() returns trigger
    language plpgsql as
$$
begin
    if new.parent_task_id is null then
        return new;
    end if;
    if exists (
        with recursive ancestor (id, parent_task_id) as (
            select t.id, t.parent_task_id from task t where t.id = new.parent_task_id
            union all
            select t.id, t.parent_task_id from task t join ancestor a on t.id = a.parent_task_id
        )
        select 1 from ancestor where id = new.id
    ) then
        raise exception 'Task % cannot become a subtask of its own subtask %', new.id, new.parent_task_id
            using errcode = 'check_violation', constraint = 'ck_task_no_cycle';
    end if;
    return new;
end;
$$;

create trigger trg_task_prevent_cycle
    before insert or update of parent_task_id on task
    for each row
execute function task_prevent_cycle();

-- A task's stage must belong to its list's workflow. Checked at commit (deferred), so a
-- transaction can move a task to another list, or switch a list's workflow, and remap the stages
-- in the same transaction.
create function task_check_stage() returns trigger
    language plpgsql as
$$
begin
    if exists (
        select 1
        from task t
                 join task_list l on l.id = t.list_id
                 join stage s on s.id = t.stage_id
        where t.id = new.id
          and s.workflow_id <> l.workflow_id
    ) then
        raise exception 'Stage of task % does not belong to the workflow of its list', new.id
            using errcode = 'check_violation', constraint = 'ck_task_stage_in_workflow';
    end if;
    return null;
end;
$$;

create constraint trigger trg_task_check_stage
    after insert or update of stage_id, list_id on task
    deferrable initially deferred
    for each row
execute function task_check_stage();

create function task_list_check_stages() returns trigger
    language plpgsql as
$$
begin
    if exists (
        select 1
        from task t
                 join stage s on s.id = t.stage_id
        where t.list_id = new.id
          and s.workflow_id <> new.workflow_id
    ) then
        raise exception 'List % has tasks with stages outside its workflow', new.id
            using errcode = 'check_violation', constraint = 'ck_task_stage_in_workflow';
    end if;
    return null;
end;
$$;

create constraint trigger trg_task_list_check_stages
    after update of workflow_id on task_list
    deferrable initially deferred
    for each row
execute function task_list_check_stages();

create table task_assignee (
    task_id     uuid        not null,
    user_id     uuid        not null,
    assigned_at timestamptz not null default now(),
    constraint pk_task_assignee primary key (task_id, user_id),
    constraint fk_task_assignee_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_task_assignee_user foreign key (user_id) references app_user (id) on delete cascade
);

create index ix_task_assignee_user on task_assignee (user_id);

-- People who get notified about changes to a task (assignees and the creator watch by default).
create table task_watcher (
    task_id    uuid        not null,
    user_id    uuid        not null,
    created_at timestamptz not null default now(),
    constraint pk_task_watcher primary key (task_id, user_id),
    constraint fk_task_watcher_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_task_watcher_user foreign key (user_id) references app_user (id) on delete cascade
);

create index ix_task_watcher_user on task_watcher (user_id);

-- Links between tasks, also across lists and spaces.
create table task_relation (
    id           uuid        not null default uuidv7(),
    from_task_id uuid        not null,
    to_task_id   uuid        not null,
    type         text        not null,
    created_at   timestamptz not null default now(),
    created_by   uuid,
    constraint pk_task_relation primary key (id),
    constraint fk_task_relation_from foreign key (from_task_id) references task (id) on delete cascade,
    constraint fk_task_relation_to foreign key (to_task_id) references task (id) on delete cascade,
    constraint fk_task_relation_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint uq_task_relation unique (from_task_id, to_task_id, type),
    constraint ck_task_relation_type check (type in ('BLOCKS', 'RELATES_TO', 'DUPLICATES')),
    constraint ck_task_relation_not_self check (from_task_id <> to_task_id)
);

create index ix_task_relation_to on task_relation (to_task_id);

-- The value of a property on a task. The JSON shape depends on the property type
-- (PropertyValue in :shared, docs/domain-model.md#property-values).
create table task_property_value (
    task_id     uuid        not null,
    property_id uuid        not null,
    value       jsonb       not null,
    updated_at  timestamptz not null default now(),
    updated_by  uuid,
    constraint pk_task_property_value primary key (task_id, property_id),
    constraint fk_task_property_value_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_task_property_value_property foreign key (property_id) references property_definition (id) on delete cascade,
    constraint fk_task_property_value_updated_by foreign key (updated_by) references app_user (id) on delete set null
);

create index ix_task_property_value_property on task_property_value (property_id);

-- Saved ways of looking at tasks (list, board per stage, calendar, ...) with filters and sorting.
-- Belongs to a whole space or to one list; private to one user or shared (owner_user_id null).
create table saved_view (
    id            uuid             not null default uuidv7(),
    space_id      uuid,
    list_id       uuid,
    owner_user_id uuid,
    name          text             not null,
    type          text             not null,
    config        jsonb            not null default '{}',
    position      double precision not null default 0,
    created_at    timestamptz      not null default now(),
    created_by    uuid,
    updated_at    timestamptz      not null default now(),
    updated_by    uuid,
    version       bigint           not null default 0,
    constraint pk_saved_view primary key (id),
    constraint fk_saved_view_space foreign key (space_id) references space (id) on delete cascade,
    constraint fk_saved_view_list foreign key (list_id) references task_list (id) on delete cascade,
    constraint fk_saved_view_owner foreign key (owner_user_id) references app_user (id) on delete cascade,
    constraint fk_saved_view_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_saved_view_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_saved_view_scope check (num_nonnulls(space_id, list_id) = 1),
    constraint ck_saved_view_type check (type in ('LIST', 'BOARD', 'CALENDAR', 'TABLE', 'TIMELINE')),
    constraint ck_saved_view_name check (length(btrim(name)) between 1 and 200),
    constraint ck_saved_view_config check (jsonb_typeof(config) = 'object')
);

create index ix_saved_view_space on saved_view (space_id) where space_id is not null;
create index ix_saved_view_list on saved_view (list_id) where list_id is not null;
