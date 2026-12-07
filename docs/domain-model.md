# Domain model

How PMS structures its data. The schema lives in the Flyway migrations
(`backend/src/main/resources/db/migration`), the API types and pure rules in `:shared`. The
decisions behind it are in ADRs [0009](adr/0009-space-tree-with-inheritance.md) to
[0012](adr/0012-asciidoc-rich-text-and-attachment-references.md).

## Overview

```mermaid
erDiagram
    space ||--o{ space : "parent of"
    space ||--o{ space_grant : "access"
    space ||--o{ space_setting : "settings"
    space ||--o{ workflow : "defines"
    space ||--o{ property_definition : "defines"
    space ||--o{ task_list : "contains"
    workflow ||--|{ stage : "ordered stages"
    property_definition ||--o{ property_option : "choices"
    task_list }o--|| workflow : "uses"
    task_list ||--o{ list_property : "uses / hides"
    task_list ||--o{ task : "contains"
    task ||--o{ task : "subtasks"
    task }o--|| stage : "is in"
    task ||--o{ task_property_value : "values"
    task ||--o{ comment : "comments"
    task ||--o{ task_attachment : "attachments section"
    attachment ||--o{ task_attachment : "used by"
    app_user ||--o{ user_identity : "logs in with"
    app_user ||--o{ directory_group_member : "member of"
    directory_group ||--o{ directory_group_member : "members"
    space_grant }o--o| app_user : "for user"
    space_grant }o--o| directory_group : "for group"
```

## Spaces

- A **space** groups related work (e.g. *Media*, *Media › Streaming*). Spaces form **one tree**:
  every space has exactly one parent, so a space appears exactly once.
- The root is the single **GLOBAL** space (`WellKnownIds.GLOBAL_SPACE`). It holds what applies
  everywhere: org-wide workflows, properties, settings and access. It never contains lists. Every
  "top-level" space is a child of GLOBAL.
- The database enforces this: one GLOBAL row, every other space has a parent, and a trigger refuses
  to move a space below its own descendant.
- Sibling names are unique (case-insensitive) among non-archived spaces.

### Access

Levels, each including the ones before it (`PermissionLevel`):

| Level | May |
|-------|-----|
| `VIEW` | read everything in the space |
| `COMMENT` | + write comments |
| `EDIT` | + create and change lists and tasks |
| `MANAGE` | + the space itself: settings, workflows, properties, sub-spaces, access |

A **grant** (`space_grant`) gives a level to one **user**, a **directory group** (e.g. a Planning
Center team or team position) or **all users**. The effective level of a user in a space is the
**highest** level of all matching grants on that space **and all its ancestors**. A sub-space can
therefore raise a level but never lower it (`AccessResolver` in `:shared`). System administrators
(`app_user.is_admin`) have `MANAGE` everywhere.

Without `VIEW`, the API answers 404 for a space, so its existence doesn't leak. A user who can see
a sub-space but not its parent sees the sub-space as a top-level entry.

### Settings

`space_setting` holds `key → JSON value` per space. The effective value is the one set on the
**deepest** space on the path from GLOBAL down to the space asked about; if none sets it, the code
default applies (`SpaceSettings` / `SettingsResolver` in `:shared`). Some keys are `GLOBAL_ONLY`
(e.g. the time zone and the login policy). New settings are added to `SpaceSettings`, no migration
needed.

## Directory (Planning Center)

`directory_group` mirrors the Planning Center concepts that access can be based on:

| Kind | Planning Center concept |
|------|-------------------------|
| `SERVICES_TEAM` | anyone with a position in a Services team |
| `SERVICES_TEAM_POSITION` | one position in a team (parent: the team) |
| `SERVICES_TEAM_LEADERS` | the leaders of a team (parent: the team) |
| `GROUPS_GROUP` | a group in the Groups app |
| `PEOPLE_LIST` | a People list (reserved, not synced yet) |
| `APP_PERMISSION` | a permission in an app, external id `<app>:<level>`, e.g. `services:Editor`, `organization:Administrator` |
| `CUSTOM` | a group managed inside PMS |

A user's memberships are refreshed at every Planning Center login. Each kind is replaced on its
own; if one API call fails, that kind keeps its previous memberships.

## Lists: sections and projects

A **list** (`task_list`, `TaskListDto`) lives in a space and is one of:

- **SECTION**: a permanent category (*Reparaties*, *Verbeteringen*). No period, never completed.
- **PROJECT**: work that ends. The period (`start_date`, `end_date`) may be known (an event) or
  open (a renovation). Status: `ACTIVE`, `ON_HOLD`, `COMPLETED`, `CANCELLED`; closing sets
  `closed_at`.

Any list can be a **template** (`is_template`); new lists remember the template they came from.

### Workflows and stages

A **workflow** is a named, ordered set of **stages**, defined on a space and usable by every list
in that space and below. Each list picks one workflow. The default for new lists is the
`workflow.default` setting (seeded on GLOBAL: *Standaard* with *Te doen → Bezig → Klaar*, plus
*Geannuleerd*).

Every stage has a fixed **category** (`NOT_STARTED`, `IN_PROGRESS`, `DONE`, `CANCELLED`), so PMS
knows what a stage means whatever it is called. A task's stage must belong to its list's workflow
(checked by a deferred database trigger, so a transaction can switch workflows and remap stages).

### Properties (custom fields)

A **property definition** is defined on a space and is available in that space and below. Per
property you choose:

- `applies_to_all_lists = true`: shown on every list below the space (e.g. *Locatie*). A list can
  hide it.
- `applies_to_all_lists = false`: a list opts in (e.g. *Serienummer* only on *Reparaties*).

`list_property` holds the per-list choices (enabled, required, position).
`EffectiveProperties.forList` in `:shared` computes what a list shows.

Types: `TEXT`, `RICH_TEXT`, `NUMBER`, `CHECKBOX`, `DATE`, `DATE_TIME`, `SELECT`, `MULTI_SELECT`,
`USERS`, `URL`, `EMAIL`, `PHONE`, `ATTACHMENTS`. Select options are rows (`property_option`), and
values store option ids, so renaming an option never touches task data.

#### Property values

`task_property_value.value` stores a `PropertyValue` from `:shared` as type-tagged JSON, so stored
values are self-describing:

```json
{"type": "DATE", "date": "2026-12-24"}
{"type": "MULTI_SELECT", "optionIds": ["0193…", "0193…"]}
{"type": "RICH_TEXT", "asciidoc": "Zie image::attachment:0193…[foto]"}
```

## Tasks

- A task belongs to one list and has one stage. Tasks get a short number (`#123`) unique across
  PMS.
- **Subtasks** (`parent_task_id`) live in the same list as their parent (composite foreign key).
  Moving a parent to another list moves its whole subtree along. Cycles are refused.
- Dates and times (`start_date`/`start_time`, `due_date`/`due_time`) are wall-clock values in the
  organisation's time zone (`general.time_zone`).
- Also: priority, assignees, watchers, relations between tasks (`BLOCKS`, `RELATES_TO`,
  `DUPLICATES`, also across lists), and `recurrence_rule` (reserved for recurring tasks such as
  weekly service preparation).

## Rich text, comments and attachments

All rich text (descriptions, `RICH_TEXT` properties, comments) is **AsciiDoc**. Files are
referenced as `attachment:<uuid>`, as the target of standard macros:

```asciidoc
image::attachment:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b[Kabelschema]
Zie link:attachment:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8c[offerte.pdf].
```

`task_attachment` is the task's **attachments section**: one row per place the task uses a file
(`UPLOAD`, `DESCRIPTION`, `COMMENT` with the comment id, `PROPERTY` with the property id). The
backend rebuilds these rows (`TaskAttachmentIndexer`, using `TaskAttachmentIndex` from `:shared`)
in the same transaction as every change to a description, comment or property value, so listing
all attachments of a task is a single query. References to unknown files are ignored.

Downloading a file requires `VIEW` on the space it was uploaded in (`attachment.space_id`).
Referencing a file never grants access to it.

Deleting a file **hides** it (`deleted_at`, `deleted_by`) but keeps its `task_attachment` rows, so
restoring it brings it back everywhere it was used, even if the text that references it was
edited in the meantime. After 30 days housekeeping removes the bytes and the row for good.

When a file must not stay around (e.g. personal data uploaded by mistake), the uploader or a
manager can **delete it permanently** right away. That removes the row (and every
`task_attachment` row), the id from ATTACHMENTS property values, and, once the transaction has
committed, the bytes. References in text stay and show as a missing file. The history records
that a file was purged, but not its name.

### Mentions

Comments can @-mention people with `mention:<user-id>[Name]` (`Mentions` in `:shared`):

```asciidoc
Kun jij hiernaar kijken, mention:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b[Anna]?
```

Mentioned people who can see the task get a `comment.mentioned` notification and start watching
it. Editing a comment only notifies people who weren't mentioned before. Mentions are read from
the text when needed; they are not stored separately.

`task_comment_read` keeps, per person and task, up to when they have read the comments. Other
people's comments after that are unread: the dot on a task's conversation. It is private to each
person, so changing it publishes no live update.

## History, live updates and notifications

- `activity`: human-readable history per space/list/task (`ActivityTypes` in `:shared`). Types are
  open-ended strings, so new kinds need no migration.
- `change_event`: the feed behind live updates (ADR [0011](adr/0011-live-updates-over-websockets.md)).
- `notification`: per-user notifications: assigned, stage changed, comment added, mentioned
  ([api](api.md#notifications)). Users can mute types in their settings.
- `external_link`: links from a list or task to something outside PMS, e.g. the Planning Center
  Services plan or Calendar event a project is for.
- `saved_view`: saved list/board/calendar views with filters, per space or list, private or shared.

## Conventions

- Primary keys are **UUIDv7** (time-ordered), generated by the backend (`newId()`), or by
  `uuidv7()` for seed rows.
- Editable records carry `created_at/by`, `updated_at/by` and an optimistic-lock `version`.
- **Archive, don't delete**: spaces, lists, tasks, workflows, stages, properties and options have
  `archived_at`. Deleting content is restricted by foreign keys; configuration (grants, settings,
  views) cascades.
- **Ordering**: siblings are ordered by a `position` (double), a fractional rank: an item moved
  between two others gets the midpoint, so nothing else changes until the gap gets too small and
  the siblings are renumbered. The server assigns positions; clients send "after A" or "before B"
  rather than numbers. A task has one position among its siblings (same list and parent), shared
  by every view of them: the list, the board (whose columns show the tasks of a stage in that
  order) and Mijn werk.
- Enumerations are stored as text with a check constraint, and map to the enums in `:shared`.
