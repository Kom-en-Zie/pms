package nl.komenzie.pms.shared.access

import nl.komenzie.pms.shared.space.SpaceTree
import kotlin.uuid.Uuid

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
