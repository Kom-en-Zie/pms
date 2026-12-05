# Architecture

This document describes how PMS (Project Management System) is put together. The reasons behind the larger decisions are in the
[ADRs](adr/README.md).

## Overview

PMS is a Kotlin codebase from database to UI:

- **`backend`**: a Quarkus REST API on the JVM, backed by PostgreSQL.
- **`composeApp`**: a Compose Multiplatform client. It is compiled to WebAssembly for the browser
  today. Android and iOS targets will be added to the same module later.
- **`shared`**: a Kotlin Multiplatform library that both use. It holds the API contract and the
  domain rules.

```mermaid
flowchart LR
    subgraph clients["composeApp (Compose Multiplatform)"]
        web["wasmJs<br/>(now)"]
        android["Android<br/>(later)"]
        ios["iOS<br/>(later)"]
    end
    shared["shared<br/>(Kotlin Multiplatform: jvm, wasmJs, …)"]
    backend["backend<br/>(Quarkus, JVM)"]

    clients --> shared
    backend --> shared
```

## Code sharing strategy

The aim is to write every piece of logic once. Code moves "down" to the most widely shared place
it can live:

| Module / source set         | What belongs here                                                                 | What does not |
|-----------------------------|-----------------------------------------------------------------------------------|---------------|
| `shared` · `commonMain`     | API DTOs (`@Serializable`), API paths, domain enums and value types, validation rules, pure business logic | Anything that depends on Quarkus, Compose, Ktor, JDBC or a platform API |
| `composeApp` · `commonMain` | All UI (screens, components, theme), navigation, view models, API client, client-side state | Platform entry points |
| `composeApp` · `wasmJsMain` | The web entry point (`main()`), browser-only `actual`s                            | UI code |
| `composeApp` · `androidMain` / `iosMain` (later) | App entry points, platform `actual`s (e.g. secure token storage)   | UI code |
| `backend`                   | REST resources, services, persistence, security, integrations                     | DTO definitions (use `shared`) |

Rules of thumb:

1. **A DTO is defined once, in `shared`.** The backend returns it and the client decodes it. Both
   use kotlinx.serialization, so the JSON shape cannot drift.
2. **Validation rules live in `shared`.** The client uses them for instant feedback and the backend
   enforces them. The backend is always the authority.
3. **Do not leak JPA entities.** Backend entities are mapped to `shared` DTOs at the REST boundary.
4. **`expect`/`actual` is a last resort.** Prefer an interface in common code with
   platform implementations injected at the entry point.

## Package structure

The base package is `nl.komenzie.pms`. Code is organised **by feature first**, then by layer.

```
shared      nl.komenzie.pms.shared.api           ApiPaths, cross-cutting API types (errors, paging)
            nl.komenzie.pms.shared.<feature>     DTOs, enums, validation for one feature

backend     nl.komenzie.pms.<feature>            e.g. nl.komenzie.pms.task
              ├── <Feature>Resource.kt           JAX-RS resource (REST endpoints), one per URL prefix
              ├── <Feature>Service.kt            business logic, transactions; one service per concern
              │                                  (e.g. TaskService, TaskMoveService, TaskPeopleService)
              ├── <Feature>Entity.kt             JPA entity + Panache repository
              └── <Feature>Mapper.kt             entity ⇄ shared DTO
            nl.komenzie.pms.common               cross-cutting: error mapping, security, config

composeApp  nl.komenzie.pms.app                  App(): theme, session, logged-in AppGraph
            nl.komenzie.pms.app.shell            AppShell, screens and transitions, rememberModel; navbar/ (top and bottom bars)
            nl.komenzie.pms.app.navigation       Route, Tab, Navigator (back stack per tab, synced with browser history)
            nl.komenzie.pms.app.data             ApiClient (Ktor), LiveUpdates, AppGraph, Resource (cached, refreshable data)
            nl.komenzie.pms.app.designsystem     the Tractie-based components (ADR 0013), one per file, in
                                                 theme, foundation, icons, button, input, chip, overlay,
                                                 layout, feedback and date
            nl.komenzie.pms.app.components       PMS components used by several screens (avatar, stage tag,
                                                 quick add, stage menu, …)
            nl.komenzie.pms.app.format           dates and file sizes as text
            nl.komenzie.pms.app.richtext         AsciiDoc parser and renderer, editor, mention/ (@-mentions)
            nl.komenzie.pms.app.<feature>        <Feature>Screen.kt with its model and its parts in sub-packages
                                                 (spaces, lists, tasks, mytasks, manage, account, ...)
```

The domain packages (`space`, `workflow`, `property`, `list`, `task`, `comment`, `attachment`, ...)
are described in the [domain model](domain-model.md).

### Client data flow

- Each screen has a small model created with `rememberModel(keys)`: it gets its own coroutine
  scope, cancelled when the screen leaves the composition.
- Server data is held in `Resource`s. A resource starts with the last cached value (so returning
  to a screen shows data at once), refreshes in the background, and refreshes again when a
  relevant live change arrives (`AppGraph.changes(...)`).
- Quick actions (add task, tick off, change stage, assign) update the resource first and call the
  API after; a failure rolls back and shows a snackbar (`AppGraph.attempt`).

## Runtime topology

```mermaid
flowchart LR
    user["Browser"] -->|HTTP :8080| nginx["frontend<br/>nginx"]
    nginx -->|"/ (static)"| bundle[("Wasm bundle")]
    nginx -->|"/api/*, WebSocket /api/live"| backend["backend<br/>Quarkus :8080"]
    backend -->|JDBC| db[("db<br/>PostgreSQL 19")]
```

- The **frontend** container serves the static Wasm bundle and reverse-proxies `/api/*` to the
  backend. The browser only sees one origin, so there is **no CORS**. When authentication arrives,
  session cookies will just work.
- **Live updates** use one WebSocket per client at `/api/live`, through the same proxy
  ([ADR 0011](adr/0011-live-updates-over-websockets.md)).
- The **backend** and **db** containers are not published to the host. Only nginx is.
- **TLS** is terminated outside this stack, by whatever reverse proxy the hosting environment
  provides. The hosting target is still an open question (see the [roadmap](roadmap.md)).
- Health endpoints: `/q/health/live` and `/q/health/ready` on the backend (not proxied).

## API conventions

- All REST endpoints live under **`/api`** (`ApiPaths.BASE` in `shared`, `quarkus.rest.path` in the backend).
  The endpoint list and conventions (PATCH, placement, archive vs delete) are in [api.md](api.md).
- One resource class per URL prefix (`/spaces`, `/lists`, `/tasks`, ...). Sub-collections such as
  `/spaces/{id}/workflows` live in the prefix's resource and delegate to their feature's service.
- Services take a `Caller` (from `CurrentUser.caller()`) and use `Guards` to load a record and check
  the caller's level in one call.
- JSON is produced and consumed with **kotlinx.serialization** on both sides
  (`quarkus-rest-kotlin-serialization` on the backend, Ktor `ContentNegotiation` on the client).
- **Identifiers** are UUIDs (`kotlin.uuid.Uuid`) serialised as strings.
- **Time** uses kotlinx-datetime: `Instant` for moments, `LocalDate`/`LocalDateTime` for calendar
  values, serialised as ISO-8601 strings. Store moments as `timestamptz`.
- **Errors** use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`),
  with a stable `code` and validation `errors` (`ProblemDetails` in `:shared`). Throw a
  `ProblemException` subclass in the backend.
- **Writes** that change visible data call `ChangePublisher.publish` in the same transaction, so
  other devices update live.
- **Versioning**: no version prefix while the only client is the web app, which is always deployed
  together with the backend. Only make additive, backwards-compatible changes. Introduce explicit
  versioning before the first mobile release, because old app versions stay installed on devices.
- The OpenAPI document is generated at `/q/openapi`, and Swagger UI is at `/q/swagger-ui` in dev mode.

## Persistence

- **PostgreSQL 19**. The same major version runs everywhere: Dev Services in dev and test, and the
  `db` container in Docker.
- **Flyway owns the schema.** Migrations live in `backend/src/main/resources/db/migration` and run at
  startup. Hibernate is configured with `schema-management.strategy=none` and never alters the schema.
- **Hibernate ORM with Panache (Kotlin)** handles data access. Entities stay inside the backend.
  Columns are snake_case (`PhysicalNamingStrategySnakeCaseImpl`); foreign keys are plain `UUID`
  properties rather than JPA relations. `jsonb` columns are mapped as raw JSON strings and
  (de)serialised with `PmsJson` in the mappers.
- Tests run with `schema-management.strategy=validate`, so an entity that doesn't match the
  migrations fails the build.

## Configuration

- Backend configuration is in `backend/src/main/resources/application.properties`, with
  `%dev` / `%test` / `%prod` profiles.
- Production values (database URL and credentials) come from **environment variables**, which
  `compose.yaml` fills from a git-ignored `.env` file. See `.env.example`.
- **This repository is public.** Never commit secrets, real hostnames of internal systems, or
  personal data. Test data must be fictional.

## Target platforms

| Platform | Status  | Notes |
|----------|---------|-------|
| Web (Wasm) | Active | Needs a browser with WasmGC support (current Chrome, Edge, Firefox and Safari 18.2+). See [ADR 0004](adr/0004-web-first-with-compose-wasm.md). |
| Android  | Planned | Add an Android target to `composeApp` and `shared`, plus an Android application entry point. |
| iOS      | Planned | Add iOS targets to `composeApp` and `shared`, plus an Xcode `iosApp` wrapper project. |
