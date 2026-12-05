package nl.komenzie.pms.shared.auth

import kotlinx.serialization.Serializable

/** Where a login identity or session comes from. Stored as text in the database. */
@Serializable
enum class AuthProvider {
    PLANNING_CENTER,

    /** The development login ("developer-admin"). Never enabled in production by default. */
    DEVELOPMENT,
}

/** What the login screen should offer. Returned by `GET /api/auth/options` without a session. */
@Serializable
data class AuthOptionsDto(
    val planningCenter: Boolean,
    /** Present only when the server explicitly enables the development login. */
    val developmentLogin: DevelopmentLoginDto? = null,
)

@Serializable
data class DevelopmentLoginDto(
    val username: String,
)

/** The fixed username of the development login. */
const val DEVELOPMENT_USERNAME = "developer-admin"
