-- =====================================================================================
-- Users, login identities, sessions and the (Planning Center) directory.
-- See docs/domain-model.md and docs/authentication.md.
-- =====================================================================================

-- A person who uses PMS. Created on first login.
create table app_user (
    id            uuid        not null default uuidv7(),
    display_name  text        not null,
    email         text,
    avatar_url    text,
    -- System administrators can do everything, in every space.
    is_admin      boolean     not null default false,
    -- Inactive users cannot log in, but their history (comments, activity) stays.
    is_active     boolean     not null default true,
    last_login_at timestamptz,
    created_at    timestamptz not null default now(),
    updated_at    timestamptz not null default now(),
    version       bigint      not null default 0,
    constraint pk_app_user primary key (id),
    constraint ck_app_user_display_name check (length(btrim(display_name)) between 1 and 200)
);

-- How a user logs in. One user can have several identities (e.g. Planning Center and, on a
-- developer machine, the development login).
create table user_identity (
    id            uuid        not null default uuidv7(),
    user_id       uuid        not null,
    provider      text        not null,
    -- OIDC issuer and subject (`iss` / `sub`). Together they identify the account at the provider.
    issuer        text        not null,
    subject       text        not null,
    -- The provider's own id for the person, used for API calls (e.g. the Planning Center person id).
    external_id   text,
    created_at    timestamptz not null default now(),
    last_login_at timestamptz,
    constraint pk_user_identity primary key (id),
    constraint fk_user_identity_user foreign key (user_id) references app_user (id) on delete cascade,
    constraint uq_user_identity_issuer_subject unique (issuer, subject),
    constraint ck_user_identity_provider check (provider in ('PLANNING_CENTER', 'DEVELOPMENT'))
);

create index ix_user_identity_user on user_identity (user_id);

-- Server-side sessions. The browser holds a random token in an HttpOnly cookie; only its SHA-256
-- hash is stored, so a database leak does not leak usable sessions. Deleting or revoking a row
-- logs that device out immediately.
create table user_session (
    id           uuid        not null default uuidv7(),
    user_id      uuid        not null,
    token_hash   bytea       not null,
    provider     text        not null,
    user_agent   text,
    created_at   timestamptz not null default now(),
    last_seen_at timestamptz not null default now(),
    expires_at   timestamptz not null,
    revoked_at   timestamptz,
    constraint pk_user_session primary key (id),
    constraint fk_user_session_user foreign key (user_id) references app_user (id) on delete cascade,
    constraint uq_user_session_token_hash unique (token_hash),
    constraint ck_user_session_provider check (provider in ('PLANNING_CENTER', 'DEVELOPMENT')),
    constraint ck_user_session_expiry check (expires_at > created_at)
);

create index ix_user_session_user on user_session (user_id);
create index ix_user_session_expires_at on user_session (expires_at);

-- Personal preferences (theme, notification choices, last opened space, ...).
create table user_setting (
    user_id    uuid        not null,
    key        text        not null,
    value      jsonb       not null,
    updated_at timestamptz not null default now(),
    constraint pk_user_setting primary key (user_id, key),
    constraint fk_user_setting_user foreign key (user_id) references app_user (id) on delete cascade,
    constraint ck_user_setting_key check (key ~ '^[a-z][a-z0-9_.]*$')
);

-- Groups of people that access can be granted to. Most are mirrored from Planning Center (teams,
-- team positions, team leaders, groups, lists, app permissions) and refreshed when a member logs in.
-- `CUSTOM` groups are managed inside PMS.
create table directory_group (
    id          uuid        not null default uuidv7(),
    provider    text        not null,
    kind        text        not null,
    -- The provider's id. For APP_PERMISSION it is '<app>:<permission>', e.g. 'services:Editor'.
    external_id text,
    -- e.g. a team position or the team leaders belong to their team.
    parent_id   uuid,
    name        text        not null,
    synced_at   timestamptz,
    archived_at timestamptz,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now(),
    constraint pk_directory_group primary key (id),
    constraint fk_directory_group_parent foreign key (parent_id) references directory_group (id) on delete cascade,
    constraint uq_directory_group_external unique (provider, kind, external_id),
    constraint ck_directory_group_provider check (provider in ('PLANNING_CENTER', 'PMS')),
    constraint ck_directory_group_kind check (kind in (
        'SERVICES_TEAM', 'SERVICES_TEAM_POSITION', 'SERVICES_TEAM_LEADERS',
        'GROUPS_GROUP', 'PEOPLE_LIST', 'APP_PERMISSION', 'CUSTOM')),
    constraint ck_directory_group_source check (
        (provider = 'PMS' and kind = 'CUSTOM' and external_id is null)
        or (provider = 'PLANNING_CENTER' and kind <> 'CUSTOM' and external_id is not null)),
    constraint ck_directory_group_name check (length(btrim(name)) between 1 and 200)
);

create index ix_directory_group_parent on directory_group (parent_id);

create table directory_group_member (
    group_id  uuid        not null,
    user_id   uuid        not null,
    synced_at timestamptz not null default now(),
    constraint pk_directory_group_member primary key (group_id, user_id),
    constraint fk_directory_group_member_group foreign key (group_id) references directory_group (id) on delete cascade,
    constraint fk_directory_group_member_user foreign key (user_id) references app_user (id) on delete cascade
);

create index ix_directory_group_member_user on directory_group_member (user_id);
