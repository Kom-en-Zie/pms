# REST API

Every endpoint is under `/api`, takes and returns JSON (kotlinx.serialization, types in `:shared`)
and needs a session unless marked *public*. Paths are built with `ApiPaths` in `:shared`. The
generated OpenAPI document is at `/q/openapi` (Swagger UI at `/q/swagger-ui` in dev mode).

## Conventions

- **Create** (`POST`) answers `201` with the new resource. **Delete** answers `204`.
- **PATCH** changes only the fields you send. A field that can be empty is wrapped:
  `{"dueDate": {"value": "2026-12-24"}}` sets it, `{"dueDate": {"value": null}}` clears it, leaving it
  out keeps it (`Patch<T>`). Send `expectedVersion` to get `409 conflict.stale` instead of
  overwriting someone else's change.
- **Order** is given with a `placement`: `{"type":"START"}`, `{"type":"END"}` (default),
  `{"type":"AFTER","id":"…"}` or `{"type":"BEFORE","id":"…"}`. The server computes positions
  (`Ordering` in `:shared`).
- **Archive vs delete**: most things are archived with `PATCH {"archived": true}`. `DELETE` removes for
  good and is refused (`409`) when something still depends on it.
- **Errors** are RFC 9457 problem details (`application/problem+json`) with a stable `code` and, for
  invalid input, `errors: [{field, code}]`. Without `VIEW` a resource answers `404`, so its existence
  doesn't leak; with too low a level it answers `403`.
- **Live updates**: every change is pushed over the WebSocket at `/api/live`
  ([ADR 0011](adr/0011-live-updates-over-websockets.md)), usually with the new DTO as `data`.

Levels: `VIEW < COMMENT < EDIT < MANAGE` ([domain model](domain-model.md#access)). "Admin" means a
system administrator.

## Auth and the current user

| Method | Path | Who | What |
|--------|------|-----|------|
| GET | `/auth/options` | public | Login options for the login screen |
| POST | `/auth/dev-login` | public, dev/test only | Log in as `developer-admin` |
| GET | `/auth/planning-center/login` | public | Start the Planning Center login (browser navigation) |
| POST | `/auth/logout` | public | End this session |
| GET | `/me` | anyone | The logged-in user |
| GET · PUT · DELETE | `/me/settings` · `/me/settings/{key}` | anyone | Personal settings (any JSON value) |
| GET · DELETE | `/me/sessions` · `/me/sessions/{id}` | anyone | Your logged-in devices; log one out |
| GET | `/me/notifications?unreadOnly&limit` | anyone | Your notifications, newest first |
| POST | `/me/notifications/{id}/read` · `/me/notifications/read-all` | anyone | Mark as read |

## Users and directory groups

| Method | Path | Who | What |
|--------|------|-----|------|
| GET | `/users?q=` | anyone | Active users (profiles only), e.g. for pickers |
| GET | `/users/{id}` | anyone | Someone's profile: their teams and the open tasks of theirs you can see (the card behind an @-mention) |
| GET | `/users/accounts` | admin | All users with email, admin flag, last login |
| PATCH | `/users/{id}` | admin | `isAdmin`, `isActive` (deactivating logs the user out everywhere) |
| GET | `/directory/groups?kind&q&includeArchived` | anyone | Groups to grant access to (Planning Center and custom) |
| POST · PATCH · DELETE | `/directory/groups` · `/directory/groups/{id}` | admin | Custom groups (Planning Center groups are read-only) |
| GET | `/directory/groups/{id}/members` | anyone | Members |
| PUT · DELETE | `/directory/groups/{id}/members/{userId}` | admin | Custom group membership |

## Spaces

| Method | Path | Level | What |
|--------|------|-------|------|
| GET | `/spaces` | – | Spaces you can see, with your level in each |
| POST | `/spaces` | MANAGE on parent | Create a sub-space |
| GET · PATCH | `/spaces/{id}` | VIEW · MANAGE | Read / change (name, description, color, icon, archived) |
| DELETE | `/spaces/{id}` | MANAGE on parent | Only when empty |
| POST | `/spaces/{id}/move` | MANAGE on both | New parent + placement; refused if lists would lose their workflow or properties |
| GET | `/spaces/{id}/settings` | VIEW | Own values and the effective value (with source) of every setting |
| PUT · DELETE | `/spaces/{id}/settings/{key}` | MANAGE | Set / unset (body: the JSON value) |
| GET | `/spaces/{id}/grants` | MANAGE | Grants here and inherited ones |
| POST | `/spaces/{id}/grants` | MANAGE | Grant a level to a user, group or all users (or change it) |
| PATCH · DELETE | `/spaces/{id}/grants/{grantId}` | MANAGE | Change level / remove |
| GET · POST | `/spaces/{id}/workflows` | VIEW · MANAGE | Workflows usable here / create one |
| GET · POST | `/spaces/{id}/properties` | VIEW · MANAGE | Properties usable here / create one |
| GET · POST | `/spaces/{id}/lists?includeArchived&includeTemplates` | VIEW · EDIT | Sections and projects / create one (optionally from a template) |
| GET · POST | `/spaces/{id}/views` | VIEW · EDIT (VIEW for private) | Saved views of the space |
| POST | `/spaces/{id}/attachments` | EDIT | Upload a file (multipart field `file`) |
| GET | `/spaces/{id}/attachments/deleted` | EDIT | Deleted files that can still be restored (managers: all; others: their own) |
| GET | `/spaces/{id}/activity?before&limit` | VIEW | History, newest first |

## Workflows and properties

Reading needs sight of the owner space or a space below it; changing needs MANAGE on the owner space.

| Method | Path | What |
|--------|------|------|
| GET · PATCH · DELETE | `/workflows/{id}` | Read / change (name, description, archived) / delete when unused and not a default |
| POST | `/workflows/{id}/stages` | Add a stage |
| PATCH | `/workflows/{id}/stages/{stageId}` | Name, category, color, archived (not while in use) |
| POST | `/workflows/{id}/stages/{stageId}/move` | Reorder |
| DELETE | `/workflows/{id}/stages/{stageId}?moveTasksTo=` | Delete; tasks move to `moveTasksTo` |
| GET · PATCH · DELETE | `/properties/{id}` | Read / change (not the type) / delete with all values |
| POST | `/properties/{id}/move` | Reorder |
| POST · PATCH · DELETE | `/properties/{id}/options` · `/properties/{id}/options/{optionId}` | Options of SELECT / MULTI_SELECT; deleting removes it from all tasks |
| POST | `/properties/{id}/options/{optionId}/move` | Reorder |

A workflow always keeps a `NOT_STARTED` and a `DONE` stage.

## Sections and projects (lists)

| Method | Path | Level | What |
|--------|------|-------|------|
| GET · PATCH | `/lists/{id}` | VIEW · EDIT | Read / change (incl. project `status`, period, `isTemplate`, archived) |
| DELETE | `/lists/{id}` | MANAGE | Delete with all tasks |
| POST | `/lists/{id}/move` | EDIT on both spaces | To another space |
| PUT | `/lists/{id}/workflow` | EDIT | Switch workflow; tasks are remapped (by `stageMapping`, else by category) |
| GET | `/lists/{id}/properties` | VIEW | The properties the list shows, in order |
| PUT · DELETE | `/lists/{id}/properties/{propertyId}` | EDIT | Opt in / hide / require / reorder; reset to default |
| GET · POST | `/lists/{id}/tasks?includeArchived` | VIEW · EDIT | All tasks (subtasks included) / create one |
| GET · POST | `/lists/{id}/views` | VIEW · EDIT (VIEW for private) | Saved views |
| GET · POST | `/lists/{id}/links` | VIEW · EDIT | Links to e.g. a Planning Center plan |
| GET | `/lists/{id}/activity?before&limit` | VIEW | History |

## Tasks

| Method | Path | Level | What |
|--------|------|-------|------|
| GET | `/tasks/{id}` · `/tasks/number/{number}` | VIEW | By id / by number (`#123`) |
| PATCH | `/tasks/{id}` | EDIT | Title, description, priority, dates, recurrence, archived |
| DELETE | `/tasks/{id}` | EDIT | With all subtasks |
| POST | `/tasks/{id}/move` | EDIT on both lists | Other list, parent and/or `stageId`, + placement (absent: keeps its place among the same siblings, else last); subtasks follow, stages are remapped. A board drop is one move: stage and place |
| PUT | `/tasks/{id}/stage` | EDIT | Change stage (sets/clears `completedAt`) |
| PUT · DELETE | `/tasks/{id}/assignees/{userId}` | EDIT | Assign (notifies, makes them a watcher) / unassign |
| PUT · DELETE | `/tasks/{id}/watchers/{userId}` | VIEW for yourself, else EDIT | Watch / unwatch |
| PUT · DELETE | `/tasks/{id}/properties/{propertyId}` | EDIT | Set (body: a `PropertyValue`) / clear |
| GET · POST | `/tasks/{id}/relations` | VIEW · EDIT (+ VIEW on the other task) | Relations (`BLOCKS`, `RELATES_TO`, `DUPLICATES`) |
| DELETE | `/tasks/{id}/relations/{relationId}` | EDIT | Remove |
| GET · POST | `/tasks/{id}/comments` | VIEW · COMMENT | Comments (AsciiDoc, may @-mention people) |
| GET · PUT | `/tasks/{id}/comments/read` | VIEW | Up to when the caller has read the comments (`readUpTo`); PUT moves it forward to the newest comment seen, never back or past now |
| GET | `/tasks/{id}/mentionable?q=` | VIEW | People who can be @-mentioned here (they can see the task) |
| GET | `/tasks/{id}/attachments` | VIEW | The attachments section: every file and where it is used |
| POST | `/tasks/{id}/attachments` | EDIT | Upload into the section (multipart field `file`) |
| DELETE | `/tasks/{id}/attachments/{attachmentId}` | EDIT | Remove a direct upload from the section |
| GET · POST | `/tasks/{id}/links` | VIEW · EDIT | External links |
| GET | `/tasks/{id}/activity?before&limit` | VIEW | History |

## Comments, files, views, links

| Method | Path | Who | What |
|--------|------|-----|------|
| PATCH | `/comments/{id}` | author (COMMENT) | Edit |
| DELETE | `/comments/{id}` | author or MANAGE | Soft delete (stays as "deleted" in its thread) |
| GET | `/attachments/{id}` | VIEW on its space | Metadata |
| GET | `/attachments/{id}/content` | VIEW on its space | The file. Inline only for images, PDF, audio/video and plain text; everything else downloads. `ETag` = SHA-256 |
| DELETE | `/attachments/{id}` | uploader (EDIT) or MANAGE | Hide everywhere; restorable for 30 days, then purged |
| DELETE | `/attachments/{id}?permanent=true` | uploader (EDIT) or MANAGE | Remove for good, right away (also from the deleted list). No undo: clients must confirm first |
| POST | `/attachments/{id}/restore` | uploader (EDIT) or MANAGE | Bring a deleted file back everywhere it was used |
| PATCH · DELETE | `/views/{id}` | owner (private) or EDIT (shared) | Change / delete a saved view |
| DELETE | `/links/{id}` | EDIT | Remove an external link |

## Notifications

`GET /me/notifications` lists them. Types (`NotificationTypes` in `:shared`):

| Type | Who gets it |
|------|-------------|
| `task.assigned` | the new assignee |
| `task.stage_changed` | watchers, when someone moves the task to another stage (not for bulk remaps such as a workflow switch) |
| `comment.added` | watchers, when someone comments |
| `comment.mentioned` | people @-mentioned in a new or edited comment, if they can see the task (instead of `comment.added`) |

Nobody is notified about their own actions. To mute types, store them in the personal setting
`notifications.muted_types`, e.g. `PUT /me/settings/notifications.muted_types` with
`["task.stage_changed"]`. Assignees, commenters and mentioned people automatically watch a task.

Files are limited to 50 MiB (`pms.attachments.max-size`). They are stored in
`pms.attachments.storage-dir` (the `attachments` volume in Docker); back it up together with the
database.
