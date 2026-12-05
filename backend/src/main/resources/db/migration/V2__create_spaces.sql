-- =====================================================================================
-- Spaces: one tree with a single GLOBAL root. Every other space has exactly one parent, so a
-- space appears exactly once in the tree. Access grants and settings are inherited downwards
-- (docs/adr/0009-space-tree-with-inheritance.md).
-- =====================================================================================

create table space (
    id          uuid             not null default uuidv7(),
    parent_id   uuid,
    kind        text             not null default 'SPACE',
    name        text             not null,
    -- AsciiDoc (docs/adr/0012-asciidoc-rich-text-and-attachment-references.md)
    description text             not null default '',
    -- '#RRGGBB'
    color       text,
    -- Icon key from the client's design system.
    icon        text,
    -- Order among siblings (server-assigned, see docs/domain-model.md#ordering).
    position    double precision not null default 0,
    archived_at timestamptz,
    created_at  timestamptz      not null default now(),
    created_by  uuid,
    updated_at  timestamptz      not null default now(),
    updated_by  uuid,
    version     bigint           not null default 0,
    constraint pk_space primary key (id),
    constraint fk_space_parent foreign key (parent_id) references space (id) on delete restrict,
    constraint fk_space_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint fk_space_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_space_kind check (kind in ('GLOBAL', 'SPACE')),
    -- The GLOBAL space is the only root; every other space hangs below it.
    constraint ck_space_parent check ((kind = 'GLOBAL') = (parent_id is null)),
    constraint ck_space_not_own_parent check (parent_id <> id),
    constraint ck_space_name check (length(btrim(name)) between 1 and 200),
    constraint ck_space_color check (color is null or color ~ '^#[0-9A-Fa-f]{6}$')
);

create unique index uq_space_single_global on space (kind) where kind = 'GLOBAL';
create index ix_space_parent on space (parent_id);
create unique index uq_space_sibling_name on space (parent_id, lower(name)) where archived_at is null;

-- Refuse to move a space below itself or one of its descendants. The advisory lock serialises
-- concurrent moves, which could otherwise create a cycle together.
create function space_prevent_cycle() returns trigger
    language plpgsql as
$$
begin
    if new.parent_id is null then
        return new;
    end if;
    perform pg_advisory_xact_lock(hashtext('pms.space_tree'));
    if exists (
        with recursive ancestor (id, parent_id) as (
            select s.id, s.parent_id from space s where s.id = new.parent_id
            union all
            select s.id, s.parent_id from space s join ancestor a on s.id = a.parent_id
        )
        select 1 from ancestor where id = new.id
    ) then
        raise exception 'Space % cannot be moved below its own descendant %', new.id, new.parent_id
            using errcode = 'check_violation', constraint = 'ck_space_no_cycle';
    end if;
    return new;
end;
$$;

create trigger trg_space_prevent_cycle
    before insert or update of parent_id on space
    for each row
execute function space_prevent_cycle();

-- Who may do what in a space. The effective level of a user in a space is the highest level of
-- every grant that applies to them on that space or any of its ancestors (including GLOBAL), so a
-- sub-space can raise a level but never lower it.
create table space_grant (
    id             uuid        not null default uuidv7(),
    space_id       uuid        not null,
    principal_type text        not null,
    user_id        uuid,
    group_id       uuid,
    level          text        not null,
    created_at     timestamptz not null default now(),
    created_by     uuid,
    constraint pk_space_grant primary key (id),
    constraint fk_space_grant_space foreign key (space_id) references space (id) on delete cascade,
    constraint fk_space_grant_user foreign key (user_id) references app_user (id) on delete cascade,
    constraint fk_space_grant_group foreign key (group_id) references directory_group (id) on delete cascade,
    constraint fk_space_grant_created_by foreign key (created_by) references app_user (id) on delete set null,
    constraint ck_space_grant_principal check (
        (principal_type = 'USER' and user_id is not null and group_id is null)
        or (principal_type = 'GROUP' and group_id is not null and user_id is null)
        or (principal_type = 'ALL_USERS' and user_id is null and group_id is null)),
    constraint ck_space_grant_level check (level in ('VIEW', 'COMMENT', 'EDIT', 'MANAGE')),
    constraint uq_space_grant_principal unique nulls not distinct (space_id, principal_type, user_id, group_id)
);

create index ix_space_grant_user on space_grant (user_id) where user_id is not null;
create index ix_space_grant_group on space_grant (group_id) where group_id is not null;

-- Settings per space. The effective value is the one set on the space closest to the one asked
-- for: a sub-space overrides its parent, which overrides GLOBAL, which overrides the code default.
create table space_setting (
    space_id   uuid        not null,
    key        text        not null,
    value      jsonb       not null,
    updated_at timestamptz not null default now(),
    updated_by uuid,
    constraint pk_space_setting primary key (space_id, key),
    constraint fk_space_setting_space foreign key (space_id) references space (id) on delete cascade,
    constraint fk_space_setting_updated_by foreign key (updated_by) references app_user (id) on delete set null,
    constraint ck_space_setting_key check (key ~ '^[a-z][a-z0-9_.]*$')
);

-- The GLOBAL space. Its id is fixed so code can refer to it (WellKnownIds.GLOBAL_SPACE in :shared).
insert into space (id, kind, name, description)
values ('00000000-0000-7000-8000-000000000001', 'GLOBAL', 'Globaal',
        'Workflows, eigenschappen, instellingen en toegang die voor alle spaces gelden.');
