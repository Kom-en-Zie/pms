# PMS: Project Management System

[![CI](https://github.com/Kom-en-Zie/pms/actions/workflows/ci.yml/badge.svg)](https://github.com/Kom-en-Zie/pms/actions/workflows/ci.yml)

PMS is the project management system for the technical teams of **Kom en Zie**, mainly the
media team.

> **Status: first complete version.** The [domain model](docs/domain-model.md), the
> [REST API](docs/api.md), login (Planning Center plus a development login), live updates over
> WebSockets and the web app (spaces, sections and projects, tasks, comments with @-mentions,
> files, notifications, space management) are in place. See the [roadmap](docs/roadmap.md).

## Principles

- **Simple first.** Every screen should be obvious to a volunteer who uses it once a month.
- **Mobile first, desktop still matters.** Layouts are designed for phones first and then scale up
  to tablets and desktops. See [UX guidelines](docs/ux-guidelines.md).
- **Write it once.** Kotlin runs everywhere in the stack, so API contracts and business rules are
  shared between backend and clients, and the UI is shared between web, Android and iOS.
- **Everything runs in Docker.** You can run the whole stack with one command.

## Tech stack

| Layer    | Technology                                                                 |
|----------|----------------------------------------------------------------------------|
| Backend  | Kotlin · [Quarkus](https://quarkus.io) 4 · Hibernate ORM (Panache) · Flyway |
| Frontend | Kotlin · [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) (Wasm) · own components after NS's Tractie design system · Ktor client |
| Shared   | Kotlin Multiplatform · kotlinx.serialization · kotlinx-datetime            |
| Database | PostgreSQL 19                                                              |
| Runtime  | Docker / Docker Compose · nginx (static files + `/api` proxy)              |
| Build    | Gradle 9 (Kotlin DSL, version catalog) · JDK 25 (latest LTS)               |

Clients: **web** for now. **Android and iOS** are planned, using the same Compose code.
Login: **Planning Center** (OIDC), plus a development login when running the dev servers. See
[authentication](docs/authentication.md).

## Repository layout

```
pms/
├── shared/        Kotlin Multiplatform code used by backend AND clients (DTOs, API paths, domain rules)
├── backend/       Quarkus REST API (JVM)
├── composeApp/    Compose Multiplatform client (web now; Android/iOS later)
├── docker/        nginx configuration for the frontend image
├── docs/          Architecture, development guide, ADRs, UX guidelines
├── Dockerfile     Multi-target build: `backend` and `frontend` images
└── compose.yaml   Full stack: db + backend + frontend
```

## Quick start (Docker)

You need Docker with Compose v2.

```bash
cp .env.example .env          # then set PMS_DB_PASSWORD
docker compose up --build
```

Open <http://localhost:8080>.

## Development

You need **JDK 25** (Gradle can download it for you) and a running **Docker** daemon, which Quarkus
Dev Services uses to start PostgreSQL.

```bash
./gradlew :backend:quarkusDev                       # backend with live reload  → http://localhost:8080
./gradlew :composeApp:wasmJsBrowserDevelopmentRun   # web app with hot reload    → http://localhost:8081
./gradlew build                                     # compile + test everything
./gradlew spotlessApply                             # format code (ktlint)
```

See the [development guide](docs/development.md) for the full workflow.

## Documentation

- [Architecture](docs/architecture.md): modules, code sharing, runtime topology, conventions
- [Domain model](docs/domain-model.md): spaces, access, workflows, properties, lists, tasks, attachments
- [REST API](docs/api.md): every endpoint, who may call it, and the conventions
- [Development guide](docs/development.md): setup, daily workflow, migrations, testing
- [Authentication](docs/authentication.md): sessions, development login, Planning Center login
- [UX guidelines](docs/ux-guidelines.md): simplicity, mobile first, adaptive layouts
- [Roadmap](docs/roadmap.md): phases and open questions
- [Architecture decision records](docs/adr/README.md)
- [Contributing](CONTRIBUTING.md) · [Security policy](SECURITY.md)

## License

[GNU Affero General Public License v3.0](LICENSE). If you run a modified version as a network service,
you must make its source code available to the users of that service.
