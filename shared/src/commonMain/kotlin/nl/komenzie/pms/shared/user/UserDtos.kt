package nl.komenzie.pms.shared.user

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.auth.AuthProvider
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** Public profile of a user, as shown next to tasks, comments and assignees. */
@Serializable
data class UserDto(
    val id: Uuid,
    val displayName: String,
    val avatarUrl: String? = null,
    val isActive: Boolean = true,
)

/** The logged-in user (`GET /api/me`). */
@Serializable
data class MeDto(
    val user: UserDto,
    val email: String? = null,
    /** System administrator: may do everything in every space. */
    val isAdmin: Boolean,
    /** How the current session was created. */
    val provider: AuthProvider,
)

/** A user as administrators see them (`GET /users/accounts`, `PATCH /users/{id}`). */
@Serializable
data class UserAccountDto(
    val user: UserDto,
    val email: String? = null,
    val isAdmin: Boolean,
    val lastLoginAt: Instant? = null,
)

/** PATCH /users/{id}. Administrators only. Deactivating a user ends their sessions. */
@Serializable
data class UpdateUserRequest(
    val isAdmin: Boolean? = null,
    val isActive: Boolean? = null,
)

/** One logged-in device (`GET /me/sessions`). */
@Serializable
data class SessionDto(
    val id: Uuid,
    val provider: AuthProvider,
    val userAgent: String? = null,
    val createdAt: Instant,
    val lastSeenAt: Instant,
    /** The session of this request. */
    val current: Boolean,
)
