package nl.komenzie.pms.directory

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.directory.CreateGroupRequest
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.directory.DirectoryProvider
import nl.komenzie.pms.shared.directory.UpdateGroupRequest
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.user.AppUserEntity
import java.time.Instant
import java.util.UUID

/**
 * Directory groups that access can be granted to. Planning Center groups are read-only here (they
 * follow Planning Center); administrators manage CUSTOM groups.
 */
@ApplicationScoped
class DirectoryService(
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    @Transactional
    fun groups(
        kind: DirectoryGroupKind?,
        query: String?,
        includeArchived: Boolean,
    ): List<DirectoryGroupDto> =
        DirectoryGroupEntity
            .list("order by lower(name)")
            .filter { (kind == null || it.kind == kind) && (includeArchived || it.archivedAt == null) }
            .filter { query.isNullOrBlank() || it.name.contains(query.trim(), ignoreCase = true) }
            .map { it.toDto() }

    @Transactional
    fun members(id: UUID): List<UserDto> {
        val group = DirectoryGroupEntity.findById(id) ?: throw NotFoundProblem("group.not_found")
        val userIds = DirectoryGroupMemberEntity.list("id.groupId", group.id).map { it.id.userId!! }
        if (userIds.isEmpty()) return emptyList()
        return AppUserEntity.list("id in ?1 order by lower(displayName)", userIds).map { it.toDto() }
    }

    @Transactional
    fun create(
        request: CreateGroupRequest,
        caller: Caller,
    ): DirectoryGroupDto {
        guards.requireAdmin(caller)
        request.validate().throwIfAny()
        val group =
            DirectoryGroupEntity().also {
                it.provider = DirectoryProvider.PMS
                it.kind = DirectoryGroupKind.CUSTOM
                it.name = request.name.trim()
            }
        group.persist()
        db.flush()
        return publish(group, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateGroupRequest,
        caller: Caller,
    ): DirectoryGroupDto {
        val group = custom(id, caller)
        request.validate().throwIfAny()
        request.name?.let { group.name = it.trim() }
        request.archived?.let { group.archivedAt = if (it) group.archivedAt ?: Instant.now() else null }
        group.updatedAt = Instant.now()
        db.flush()
        return publish(group, ChangeOperation.UPDATED, caller)
    }

    /** Deletes a custom group; grants to it disappear with it. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val group = custom(id, caller)
        group.delete()
        db.flush()
        changes.publish(EntityType.DIRECTORY_GROUP, id, ChangeOperation.DELETED, null, caller.userId)
        // Grants to the group are gone too.
        changes.publish(EntityType.SPACE_GRANT, id, ChangeOperation.DELETED, null, caller.userId)
    }

    @Transactional
    fun setMember(
        id: UUID,
        userId: UUID,
        member: Boolean,
        caller: Caller,
    ) {
        val group = custom(id, caller)
        if (AppUserEntity.findById(userId) == null) throw ValidationProblem(listOf(ValidationError("userId", "unknown_user")))
        val key = DirectoryGroupMemberId(group.id, userId)
        if (member) {
            if (DirectoryGroupMemberEntity.findById(key) == null) DirectoryGroupMemberEntity().also { it.id = key }.persist()
        } else {
            DirectoryGroupMemberEntity.deleteById(key)
        }
        db.flush()
        publish(group, ChangeOperation.UPDATED, caller)
    }

    private fun custom(
        id: UUID,
        caller: Caller,
    ): DirectoryGroupEntity {
        guards.requireAdmin(caller)
        val group = DirectoryGroupEntity.findById(id) ?: throw NotFoundProblem("group.not_found")
        if (group.kind !=
            DirectoryGroupKind.CUSTOM
        ) {
            throw ConflictProblem("group.managed_by_planning_center", "This group follows Planning Center and can't be changed here")
        }
        return group
    }

    private fun publish(
        group: DirectoryGroupEntity,
        operation: ChangeOperation,
        caller: Caller,
    ): DirectoryGroupDto {
        val dto = group.toDto()
        changes.publish(
            EntityType.DIRECTORY_GROUP,
            group.id,
            operation,
            null,
            caller.userId,
            PmsJson.encodeToJsonElement(DirectoryGroupDto.serializer(), dto),
        )
        return dto
    }
}
