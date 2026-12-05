package nl.komenzie.pms.shared.access

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.space.SpaceTree
import nl.komenzie.pms.shared.user.UserDto
import kotlin.time.Instant
import kotlin.uuid.Uuid

/**
 * Access level in a space. **Order matters:** every level includes all levels declared before it.
 */
@Serializable
enum class PermissionLevel {
    /** Read everything in the space. */
    VIEW,

    /** VIEW, plus write comments. */
    COMMENT,

    /** COMMENT, plus create and change lists and tasks. */
    EDIT,

    /** EDIT, plus the space itself: settings, workflows, properties, sub-spaces and access. */
    MANAGE,
    ;

    fun includes(required: PermissionLevel): Boolean = ordinal >= required.ordinal

    companion object {
        fun max(
            a: PermissionLevel?,
            b: PermissionLevel?,
        ): PermissionLevel? =
            when {
                a == null -> b
                b == null -> a
                else -> if (a.ordinal >= b.ordinal) a else b
            }
    }
}

/** Who a grant is for. */
@Serializable
sealed interface Principal {
    /** One user. */
    @Serializable
    @SerialName("USER")
    data class User(
        val userId: Uuid,
    ) : Principal

    /** Every member of a directory group (e.g. a Planning Center team or team position). */
    @Serializable
    @SerialName("GROUP")
    data class Group(
        val groupId: Uuid,
    ) : Principal

    /** Everyone who can log in. */
    @Serializable
    @SerialName("ALL_USERS")
    data object AllUsers : Principal
}

/** Stored values of `space_grant.principal_type`. */
enum class PrincipalType { USER, GROUP, ALL_USERS }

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

/** The facts about a user that grants are matched against. */
data class AccessSubject(
    val userId: Uuid,
    val groupIds: Set<Uuid>,
    val isAdmin: Boolean,
)

/** A grant reduced to what [AccessResolver] needs. */
data class Grant(
    val spaceId: Uuid,
    val principal: Principal,
    val level: PermissionLevel,
)

/**
 * Computes effective access levels.
 *
 * The level of a subject in a space is the highest level among all grants that match the subject
 * on that space **or any ancestor** (GLOBAL included). A sub-space can therefore add access but
 * never take inherited access away. System administrators have [PermissionLevel.MANAGE] everywhere.
 */
class AccessResolver(
    private val tree: SpaceTree,
    grants: Collection<Grant>,
) {
    private val grantsBySpace: Map<Uuid, List<Grant>> = grants.groupBy { it.spaceId }

    /** Effective level in one space, or null when the subject has no access. */
    fun levelIn(
        spaceId: Uuid,
        subject: AccessSubject,
    ): PermissionLevel? {
        if (subject.isAdmin) return PermissionLevel.MANAGE
        return tree.pathFromRoot(spaceId).fold(null as PermissionLevel?) { level, id ->
            PermissionLevel.max(level, directLevel(id, subject))
        }
    }

    /** Effective level in every space where the subject has access (one pass, top-down). */
    fun levels(subject: AccessSubject): Map<Uuid, PermissionLevel> {
        val result = LinkedHashMap<Uuid, PermissionLevel>()
        for (spaceId in tree.topDown()) {
            val inherited = tree.parentOf(spaceId)?.let { result[it] }
            val level =
                if (subject.isAdmin) PermissionLevel.MANAGE else PermissionLevel.max(inherited, directLevel(spaceId, subject))
            if (level != null) result[spaceId] = level
        }
        return result
    }

    fun can(
        spaceId: Uuid,
        subject: AccessSubject,
        required: PermissionLevel,
    ): Boolean = levelIn(spaceId, subject)?.includes(required) == true

    private fun directLevel(
        spaceId: Uuid,
        subject: AccessSubject,
    ): PermissionLevel? =
        grantsBySpace[spaceId]
            .orEmpty()
            .filter { it.principal.matches(subject) }
            .maxByOrNull { it.level.ordinal }
            ?.level

    private fun Principal.matches(subject: AccessSubject): Boolean =
        when (this) {
            is Principal.User -> userId == subject.userId
            is Principal.Group -> groupId in subject.groupIds
            Principal.AllUsers -> true
        }
}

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
