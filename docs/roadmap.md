# Roadmap

## Phase 0: Foundation ✅

- Gradle multi-module build: `shared`, `backend`, `composeApp`
- Quarkus backend wired for PostgreSQL, Flyway, OpenAPI and health checks
- Compose Multiplatform web (Wasm) client skeleton
- Docker images and `compose.yaml` for the full stack
- CI (lint, build, test, Docker images) and Dependabot
- Documentation and architecture decision records

## Phase 1: Data model, login and live updates (current)

- ✅ [Domain model](domain-model.md): space tree with GLOBAL root, inherited access and settings,
  workflows and stages, properties, sections and projects, tasks and subtasks, comments,
  attachments, activity, notifications, saved views
- ✅ Sessions, development login, `CurrentUser`, space permissions (`AccessService`)
- ✅ Planning Center login and membership sync (implemented, to be tested once the OAuth
  application exists, see [authentication](authentication.md#planning-center-login))
- ✅ Live updates over a WebSocket with catch-up after reconnects
- ✅ Login screen and a first home screen with the space tree
- Design system and app shell: adaptive navigation (`NavigationSuiteScaffold`), routing,
  error/loading patterns
- REST API and screens per feature: spaces and access, workflows, properties, lists, tasks,
  comments, attachment upload/download (storage volume), AsciiDoc rendering

## Phase 2: Production with Planning Center

- Register the Planning Center OAuth application and test the login end to end
- Decide on periodic membership sync and the login policy
- First production deployment (only after this phase)

## Phase 3: Mobile apps

- API versioning
- Android and iOS targets in `shared` and `composeApp`
- Native login (authorization code + PKCE) and secure token storage
- Store distribution (Google Play / App Store, or internal distribution)

## Open questions

| Topic | Question |
|-------|----------|
| Scope | Which features does the media team need first? Which other technical teams follow? |
| Hosting | Where will PMS run in production (own server, VPS, cloud)? Who maintains it? Where are backups stored? |
| Language | Is Dutch-only UI enough, or is English needed as well? |
| Planning Center | Should PMS link projects to Services plans or Calendar events (`external_link` is ready)? |
| Attachments | Where are files stored in production, and how large may they be? |
| Web support | Do we need a JavaScript fallback for browsers without WasmGC (very old phones)? |
