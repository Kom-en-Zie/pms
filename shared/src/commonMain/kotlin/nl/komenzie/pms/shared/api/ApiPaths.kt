package nl.komenzie.pms.shared.api

/**
 * HTTP paths shared by the backend (resource definitions) and the clients (API calls),
 * so a route can never drift between the two sides.
 *
 * REST paths are relative to [BASE] (the backend mounts every resource under it). [LIVE_SOCKET] is
 * a full path because WebSocket endpoints are not mounted below the REST root.
 */
object ApiPaths {
    /** Prefix for every REST endpoint. Must match `quarkus.rest.path` in the backend. */
    const val BASE = "/api"

    const val AUTH = "/auth"

    /** GET: which login options the server offers (see `AuthOptionsDto`). */
    const val AUTH_OPTIONS = "$AUTH/options"

    /** POST: log in as the development user. Only exists when the server enables it. */
    const val AUTH_DEV_LOGIN = "$AUTH/dev-login"

    /** GET (browser navigation): start the Planning Center login. */
    const val AUTH_PLANNING_CENTER_LOGIN = "$AUTH/planning-center/login"

    /** POST: end the current session. */
    const val AUTH_LOGOUT = "$AUTH/logout"

    /** GET: the logged-in user. */
    const val ME = "/me"

    const val SPACES = "/spaces"

    /** WebSocket for live updates (full path, see the class comment). */
    const val LIVE_SOCKET = "$BASE/live"
}
