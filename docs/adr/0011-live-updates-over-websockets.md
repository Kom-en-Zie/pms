# 0011. Live updates over a WebSocket, backed by a change-event table

- Status: Accepted
- Date: 2026-12-05

## Context

Every visible data change must appear on other devices without reloading. Devices go offline
(phones in a basement auditorium) and must catch up when they reconnect. Users may only receive
changes in spaces they can see.

## Decision

- One WebSocket per client at `/api/live` (`quarkus-websockets-next`), authenticated by the session
  cookie during the upgrade. Upgrades from other origins are refused.
- Every change is written, **in the same transaction**, to `change_event` through
  `ChangePublisher`: entity type and id, operation, space, actor, and optionally the new DTO. `seq`
  only ever increases.
- **After commit** (transactional CDI observer), `LiveHub` pushes the event to every connection
  whose user can view the event's space (or to one user, for private events). Rolled-back changes
  are never sent.
- Protocol (`LiveServerMessage` / `LiveClientMessage` in `:shared`): `welcome(latestSeq)` on connect;
  a reconnecting client sends `resume(afterSeq)` and gets the missed `changes`, or
  `resync_required` if they were pruned (after 7 days) or are too many; then it reloads.
- Clients update from the event's `data` when present, otherwise they refetch the entity.

## Consequences

- Live updates come from one place: a feature only has to call `ChangePublisher.publish` next to
  its write.
- Single backend instance for now: the hub is in memory. To scale out, broadcast through
  PostgreSQL `LISTEN/NOTIFY` (the events are already in the database).
- `seq` is assigned at insert, not at commit, so two concurrent transactions can commit out of
  order. A client that resumes from its highest `seq` could miss an event in that window. That's
  acceptable at our write volume; if needed, resume with an overlap and de-duplicate by `seq`.
- nginx must pass the upgrade and keep idle connections open; the server pings every 30 seconds.
