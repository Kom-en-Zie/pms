# Authentication & authorization

PMS keeps its own server-side sessions. You get one by logging in with **Planning Center** (OIDC),
or, on a developer machine, with the **development login**. See
[ADR 0010](adr/0010-pms-sessions-and-planning-center-login.md) for the reasoning, and the
[domain model](domain-model.md#access) for permissions.

| Login | Where | Status |
|-------|-------|--------|
| Development login ("Inloggen als developer-admin") | dev and test mode | Working |
| Planning Center | everywhere | Implemented, **not tested yet**: the OAuth application doesn't exist yet |

> ⚠️ **Until Planning Center login has been tested end to end, PMS must not be reachable from the
> internet.**

## Sessions

- `POST /api/auth/dev-login` or the Planning Center login creates a row in `user_session` and sets
  the `pms_session` cookie: a random 256-bit token, `HttpOnly`, `SameSite=Strict`, `Secure` (except
  on plain-http localhost), valid for 30 days. Only the token's SHA-256 hash is stored.
- `SessionAuthenticationMechanism` authenticates REST calls and the WebSocket upgrade with that
  cookie. It also accepts `Authorization: Bearer <token>` for future mobile clients.
- `POST /api/auth/logout` revokes the session. Deactivating a user (`app_user.is_active = false`)
  ends all their sessions at once.
- API calls without a valid session get `401`, never a redirect. The client then shows the login
  screen.

### Writing endpoints

- Use `@Authenticated` (or `@RolesAllowed("admin")`) on resources. Authentication is not proactive:
  endpoints without an annotation are public.
- Get the caller from `CurrentUser` (`nl.komenzie.pms.common.security`). Never read users from
  headers or parameters.
- Check space permissions with `AccessService.require(spaceId, subject, level)`. Without `VIEW` it
  answers 404, so the existence of a space doesn't leak.
- Tests log in through the development login (`devLogin()` in the test sources).

## Development login

`GET /api/auth/options` tells the login screen what to offer. In dev and test mode it includes
the development login, and the login screen shows **"Inloggen als developer-admin"**. That user is
a system administrator.

| Property | dev / test | prod |
|----------|------------|------|
| `pms.auth.dev-login.enabled` | `true` | `PMS_DEV_LOGIN_ENABLED`, default `false` |
| `pms.auth.dev-login.allow-in-production` | n/a | `PMS_DEV_LOGIN_ALLOW_IN_PRODUCTION`, default `false` |

In production mode (the Docker image), the backend **refuses to start** with the development login
enabled unless `allow-in-production` is also `true`. To try the Docker stack on your own machine
with the button, set both in `.env`, together with `PMS_SECURE_COOKIE=false` (plain http). Never do
this on a server others can reach.

## Planning Center login

```mermaid
sequenceDiagram
    actor U as Browser
    participant B as PMS backend
    participant P as Planning Center

    U->>B: GET /api/auth/planning-center/login
    B-->>U: 302 to Planning Center (code flow + PKCE, state, nonce)
    U->>P: log in, consent
    P-->>U: 302 back to /api/auth/planning-center/login?code=…
    U->>B: callback
    B->>P: exchange code for tokens, validate id token
    B->>B: check organization_id, upsert user
    B->>P: read person, teams, positions, groups, permissions
    B-->>U: 303 to / + Set-Cookie pms_session
```

1. `quarkus-oidc` runs the authorization code flow on `/api/auth/planning-center/login` only. Its
   own cookies are limited to `/api/auth/planning-center` and dropped after login.
2. The id token's `organization_id` must equal `PMS_PCO_ORGANIZATION_ID`. Anyone with any
   Planning Center account can authorise the app, so this check is what limits PMS to Kom en Zie.
3. The user is found or created by `(issuer, subject)` in `user_identity`. Name and email come from
   the id token, the avatar and person id from `/people/v2/me`.
4. Their Planning Center memberships are mirrored into `directory_group(_member)`: Services teams,
   team positions, team leaders, Groups groups and app permissions
   ([domain model](domain-model.md#directory-planning-center)). Grants on spaces can target any of
   these groups.
5. With the global setting `access.login_policy = GRANTED_USERS_ONLY`, people without access to any
   space are refused (`/?login_error=no_access`). The default lets everyone in the organisation
   log in; they see nothing until they are granted access.
6. People listed in `PMS_PCO_ADMIN_PERSON_IDS` become PMS system administrators. Use this to
   bootstrap the first administrator.

### Setting it up

1. In Planning Center, as an organisation administrator, create an **OAuth application** in the
   developer section of `api.planningcenteronline.com`.
2. Add the redirect URI `https://<pms-host>/api/auth/planning-center/login`. For local testing,
   add `http://localhost:8080/api/auth/planning-center/login` (Docker stack) and
   `http://localhost:8081/api/auth/planning-center/login` (dev servers) as well.
3. Put the credentials in `.env` (never in git):
   ```properties
   PMS_PCO_ENABLED=true
   PMS_PCO_CLIENT_ID=…
   PMS_PCO_CLIENT_SECRET=…
   PMS_PCO_ORGANIZATION_ID=…           # Kom en Zie's Planning Center organisation id
   PMS_PCO_ADMIN_PERSON_IDS=…          # your own Planning Center person id
   PMS_FORCE_HTTPS_REDIRECT=true       # when TLS ends in front of nginx
   ```
   For `quarkusDev`, export the same variables in your shell.
4. Log in once and check that teams and positions appear in `directory_group`.

### Still to verify with a real account

The discovery document confirms the endpoints, PKCE (S256) and the claims. The rest follows the
public API documentation but hasn't been tested yet:

- the `organization_id` claim value matches the id you configure;
- the Services and Groups endpoints used for memberships
  (`/services/v2/people/{id}/person_team_position_assignments`, `/team_leaders`, `/services/v2/me`,
  `/groups/v2/people/{id}/memberships`). Each call is best-effort: a failure is logged and that
  kind of membership keeps its previous value;
- the redirect URI behind the production reverse proxy.

## Open questions

- Should memberships also be refreshed periodically, with an organisation-level credential
  (client credentials grant), so access follows Planning Center changes without a new login?
- Which People lists, if any, should be synced (`PEOPLE_LIST` is reserved)?
- Should Planning Center organisation administrators automatically be PMS administrators?
