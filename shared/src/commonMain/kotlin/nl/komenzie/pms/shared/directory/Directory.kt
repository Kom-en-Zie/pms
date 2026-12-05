package nl.komenzie.pms.shared.directory

import kotlinx.serialization.Serializable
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
