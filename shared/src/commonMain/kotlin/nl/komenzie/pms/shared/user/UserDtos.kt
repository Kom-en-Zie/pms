package nl.komenzie.pms.shared.user

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.auth.AuthProvider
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
