package nl.komenzie.pms.directory

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.auth.ExternalGroup
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.directory.DirectoryProvider
import java.time.Instant
import java.util.UUID

/** Mirrors a user's Planning Center groups into `directory_group` / `directory_group_member`. */
@ApplicationScoped
class DirectorySyncService {
    /**
     * Replaces the user's memberships, one kind at a time. Kinds that are missing from [fetched]
     * (because that API call failed) are left as they were.
     */
    @Transactional
    fun syncMemberships(
        userId: UUID,
        fetched: Map<DirectoryGroupKind, List<ExternalGroup>>,
    ) {
        val now = Instant.now()
        for ((kind, groups) in fetched) {
            val wanted = groups.filter { it.kind == kind }.mapTo(HashSet()) { upsert(it, now).id }
            val current =
                DirectoryGroupMemberEntity
                    .list("id.userId", userId)
                    .filter { DirectoryGroupEntity.findById(it.id.groupId!!)?.kind == kind }
            current.filter { it.id.groupId !in wanted }.forEach { it.delete() }
            val currentIds = current.mapTo(HashSet()) { it.id.groupId!! }
            for (groupId in wanted - currentIds) {
                DirectoryGroupMemberEntity()
                    .also {
                        it.id = DirectoryGroupMemberId(groupId, userId)
                        it.syncedAt = now
                    }.persist()
            }
            current.filter { it.id.groupId in wanted }.forEach { it.syncedAt = now }
        }
    }

    private fun upsert(
        group: ExternalGroup,
        now: Instant,
    ): DirectoryGroupEntity {
        val parentId = group.parent?.let { upsert(it, now).id }
        val entity =
            DirectoryGroupEntity.findExternal(DirectoryProvider.PLANNING_CENTER, group.kind, group.externalId)
                ?: DirectoryGroupEntity()
                    .also {
                        it.provider = DirectoryProvider.PLANNING_CENTER
                        it.kind = group.kind
                        it.externalId = group.externalId
                        it.name = group.name
                    }.also { it.persist() }
        entity.name = group.name.take(200)
        entity.parentId = parentId
        entity.syncedAt = now
        entity.archivedAt = null
        entity.updatedAt = now
        return entity
    }
}
