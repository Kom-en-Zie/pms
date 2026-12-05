# 0010. PMS-owned sessions; Planning Center OIDC only for the login handshake

- Status: Accepted (supersedes the session part of [0006](0006-defer-authentication-plan-for-planning-center-oidc.md))
- Date: 2026-12-05

## Context

ADR 0006 planned to use `quarkus-oidc` in web-app mode, where its encrypted cookie *is* the
session. Since then we need:

- a **development login** button ("log in as developer-admin") on localhost, next to Planning
  Center;
- authenticated **WebSocket** connections for live updates;
- **revocable** sessions (log out one device, deactivate a user immediately);
- later, **mobile** clients.

Planning Center supports OpenID Connect (since September 2025, discovery at
`https://api.planningcenteronline.com/.well-known/openid-configuration`, PKCE S256, claims
`name`, `email`, `organization_id`). Any Planning Center user, from any church, can authorise an
OAuth application.

## Decision

- PMS keeps **its own server-side sessions** (`user_session`): a random 256-bit token in an
  `HttpOnly`, `Secure`, `SameSite=Strict` cookie; only its SHA-256 hash is stored. A custom
  `HttpAuthenticationMechanism` authenticates REST calls and the WebSocket upgrade with it, and also
  accepts the token as a bearer token for future mobile clients.
- **Planning Center**: `quarkus-oidc` (authorization code flow with PKCE, id-token validation) runs
  only on `GET /api/auth/planning-center/login`. That endpoint checks the `organization_id` claim
  against the configured organisation, creates or updates the user, refreshes their directory
  memberships with the access token (scopes `openid people services groups`), creates a PMS session
  and drops the OIDC session.
- **Development login**: `POST /api/auth/dev-login` creates a session for `developer-admin`, a system
  administrator. Enabled in dev and test mode; production mode refuses to start with it unless a
  second flag explicitly allows it.
- Users are linked to logins through `user_identity` (provider, issuer, subject), so one user can
  have several identities.
- Proactive authentication is off: only endpoints with security annotations authenticate.

## Consequences

- One session mechanism for every login method, for REST and WebSockets. Logout and deactivation
  take effect immediately.
- Each authenticated request reads the session row. That is cheap at our scale; add a short-lived
  cache if it ever shows up in profiles.
- Planning Center tokens are not stored. Memberships are refreshed at login only; a periodic sync
  would need an organisation-level credential (Planning Center supports the client credentials
  grant).
- The redirect URI is built from forwarded headers, so nginx must pass `Host` with the port, and
  `PMS_FORCE_HTTPS_REDIRECT` must be set when TLS ends in front of nginx.
