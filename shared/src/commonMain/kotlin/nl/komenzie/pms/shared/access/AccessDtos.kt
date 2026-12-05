package nl.komenzie.pms.shared.access

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.user.UserDto
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class SpaceGrantDto(
    val id: Uuid,
    val spaceId: Uuid,
    val principal: Principal,
    val level: PermissionLevel,
    val createdAt: Instant,
    /** Filled for display when the principal is a user. */
    val user: UserDto? = null,
    /** Filled for display when the principal is a group. */
    val group: DirectoryGroupDto? = null,
)

/** POST /spaces/{id}/grants. If the principal already has a grant on the space, its level changes. */
@Serializable
data class CreateGrantRequest(
    val principal: Principal,
    val level: PermissionLevel,
)

/** PATCH /spaces/{id}/grants/{grantId}. */
@Serializable
data class UpdateGrantRequest(
    val level: PermissionLevel,
)

/** GET /spaces/{id}/grants. */
@Serializable
data class SpaceAccessDto(
    /** Grants on this space. */
    val grants: List<SpaceGrantDto>,
    /** Grants on ancestors, which also apply here. */
    val inherited: List<SpaceGrantDto>,
)
