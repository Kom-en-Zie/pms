package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.AuthenticatedSession
import nl.komenzie.pms.directory.DirectoryGroupMemberEntity
import nl.komenzie.pms.shared.access.AccessResolver
import nl.komenzie.pms.shared.access.AccessSubject
import nl.komenzie.pms.shared.access.Grant
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.PrincipalType
import nl.komenzie.pms.shared.space.SpaceNode
import nl.komenzie.pms.shared.space.SpaceTree
import nl.komenzie.pms.user.AppUserEntity
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Answers "what may this user do in this space?" using the shared [AccessResolver].
 *
 * The space tree and all grants are small, so they are kept in memory and reloaded after any
 * change to spaces or grants (see [invalidate], called by the live-update hub after commit).
 */
@ApplicationScoped
class AccessService {
    class Snapshot(
        val tree: SpaceTree,
        val resolver: AccessResolver,
    )

    private val cached = AtomicReference<Snapshot?>()
    private val generation = AtomicLong()

    fun snapshot(): Snapshot {
        cached.get()?.let { return it }
        val before = generation.get()
        val loaded = load()
        // Only cache if nothing was invalidated while loading.
        if (generation.get() == before) cached.compareAndSet(null, loaded)
        return loaded
    }

    fun invalidate() {
        generation.incrementAndGet()
        cached.set(null)
    }

    fun subjectOf(session: AuthenticatedSession): AccessSubject = subjectOf(session.userId, session.isAdmin)

    @Transactional
    fun subjectOf(
        userId: UUID,
        isAdmin: Boolean,
    ): AccessSubject =
        AccessSubject(
            userId = userId.toShared(),
            groupIds = DirectoryGroupMemberEntity.groupIdsOf(userId).mapTo(HashSet()) { it.toShared() },
            isAdmin = isAdmin,
        )

    /** Effective level, or null without access (also for spaces that don't exist). */
    fun levelIn(
        spaceId: UUID,
        subject: AccessSubject,
    ): PermissionLevel? {
        val snapshot = snapshot()
        val id = spaceId.toShared()
        return if (id in snapshot.tree) snapshot.resolver.levelIn(id, subject) else null
    }

    fun levels(subject: AccessSubject): Map<UUID, PermissionLevel> = snapshot().resolver.levels(subject).mapKeys { it.key.toJava() }

    /**
     * Fails unless the subject has [required] in the space. Without any access the space is
     * reported as not found, so its existence doesn't leak.
     */
    fun require(
        spaceId: UUID,
        subject: AccessSubject,
        required: PermissionLevel,
        notFoundCode: String = "space.not_found",
    ): PermissionLevel {
        val level = levelIn(spaceId, subject) ?: throw NotFoundProblem(notFoundCode)
        if (!level.includes(required)) throw ForbiddenProblem("permission_required", "Requires ${required.name} in this space")
        return level
    }

    /**
     * Workflows and properties of a space are used by every space below it, so they are readable
     * by anyone who can see the owner space or any space below it.
     */
    fun canSeeDefinitionsOf(
        ownerSpaceId: UUID,
        subject: AccessSubject,
    ): Boolean {
        if (subject.isAdmin) return true
        val snapshot = snapshot()
        val id = ownerSpaceId.toShared()
        if (id !in snapshot.tree) return false
        val levels = snapshot.resolver.levels(subject)
        return snapshot.tree.subtree(id).any { it in levels }
    }

    /** Active users who can see the space (system administrators included). */
    @Transactional
    fun usersWhoCanView(spaceId: UUID): Set<UUID> {
        val snapshot = snapshot()
        val id = spaceId.toShared()
        if (id !in snapshot.tree) return emptySet()
        val groups = DirectoryGroupMemberEntity.listAll().groupBy({ it.id.userId!! }, { it.id.groupId!!.toShared() })
        return AppUserEntity
            .list("isActive", true)
            .filter { user ->
                val subject = AccessSubject(user.id.toShared(), groups[user.id].orEmpty().toSet(), user.isAdmin)
                snapshot.resolver.levelIn(id, subject) != null
            }.mapTo(HashSet()) { it.id }
    }

    /** The space and its ancestors, from GLOBAL down: where definitions usable here can live. */
    fun pathFromRoot(spaceId: UUID): List<UUID> = snapshot().tree.pathFromRoot(spaceId.toShared()).map { it.toJava() }

    /** The space and every space below it. */
    fun subtree(spaceId: UUID): List<UUID> = snapshot().tree.subtree(spaceId.toShared()).map { it.toJava() }

    @Transactional
    fun load(): Snapshot {
        val tree = SpaceTree(SpaceEntity.listAll().map { SpaceNode(it.id.toShared(), it.parentId?.toShared()) })
        val grants =
            SpaceGrantEntity.listAll().map { grant ->
                val principal =
                    when (grant.principalType) {
                        PrincipalType.USER -> Principal.User(grant.userId!!.toShared())
                        PrincipalType.GROUP -> Principal.Group(grant.groupId!!.toShared())
                        PrincipalType.ALL_USERS -> Principal.AllUsers
                    }
                Grant(grant.spaceId.toShared(), principal, grant.level)
            }
        return Snapshot(tree, AccessResolver(tree, grants))
    }
}
