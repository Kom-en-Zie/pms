package nl.komenzie.pms.shared.directory

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
enum class DirectoryProvider { PLANNING_CENTER, PMS }

/** The kind of group, i.e. which Planning Center concept it mirrors. */
@Serializable
enum class DirectoryGroupKind {
    /** Everyone with a position in a Services team. */
    SERVICES_TEAM,

    /** Everyone with one specific position in a Services team (parent: the team). */
    SERVICES_TEAM_POSITION,

    /** The leaders of a Services team (parent: the team). */
    SERVICES_TEAM_LEADERS,

    /** Members of a group in the Planning Center Groups app. */
    GROUPS_GROUP,

    /** People in a Planning Center People list. */
    PEOPLE_LIST,

    /** People with a permission in a Planning Center app; external id `<app>:<permission>`. */
    APP_PERMISSION,

    /** A group managed inside PMS. */
    CUSTOM,
}

@Serializable
data class DirectoryGroupDto(
    val id: Uuid,
    val provider: DirectoryProvider,
    val kind: DirectoryGroupKind,
    val name: String,
    val externalId: String? = null,
    val parentId: Uuid? = null,
    val syncedAt: Instant? = null,
)

/** POST /directory/groups. Administrators only; creates a PMS-managed (CUSTOM) group. */
@Serializable
data class CreateGroupRequest(
    val name: String,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH)
}

/** PATCH /directory/groups/{id}. CUSTOM groups only. */
@Serializable
data class UpdateGroupRequest(
    val name: String? = null,
    val archived: Boolean? = null,
) {
    fun validate(): List<ValidationError> = name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()
}
