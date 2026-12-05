package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.directory.DirectoryGroupEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.CreateGrantRequest
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.PrincipalType
import nl.komenzie.pms.shared.access.SpaceAccessDto
import nl.komenzie.pms.shared.access.SpaceGrantDto
import nl.komenzie.pms.shared.access.UpdateGrantRequest
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.user.AppUserEntity
import java.util.UUID

/** Who may do what in a space: grants to users and groups. */
@ApplicationScoped
class SpaceGrantService(
    private val access: AccessService,
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    @Transactional
    fun grants(
        id: UUID,
        caller: Caller,
    ): SpaceAccessDto {
        guards.space(id, caller, PermissionLevel.MANAGE)
        val path = access.pathFromRoot(id)
        val all = SpaceGrantEntity.list("spaceId in ?1", path)
        val users = AppUserEntity.list("id in ?1", all.mapNotNull { it.userId }.ifEmpty { listOf(UUID(0, 0)) }).associateBy { it.id }
        val groups =
            DirectoryGroupEntity
                .list(
                    "id in ?1",
                    all.mapNotNull { it.groupId }.ifEmpty { listOf(UUID(0, 0)) },
                ).associateBy { it.id }

        fun dto(grant: SpaceGrantEntity) = grant.toDto(grant.userId?.let(users::get), grant.groupId?.let(groups::get))
        return SpaceAccessDto(
            grants = all.filter { it.spaceId == id }.map(::dto),
            inherited = all.filter { it.spaceId != id }.sortedBy { path.indexOf(it.spaceId) }.map(::dto),
        )
    }

    /** Adds a grant, or changes the level if the principal already has one on this space. */
    @Transactional
    fun addGrant(
        id: UUID,
        request: CreateGrantRequest,
        caller: Caller,
    ): SpaceGrantDto {
        guards.space(id, caller, PermissionLevel.MANAGE)
        val (type, userId, groupId) =
            when (val principal = request.principal) {
                is Principal.User -> Triple(PrincipalType.USER, principal.userId.toJava(), null)
                is Principal.Group -> Triple(PrincipalType.GROUP, null, principal.groupId.toJava())
                Principal.AllUsers -> Triple(PrincipalType.ALL_USERS, null, null)
            }
        val user =
            userId?.let {
                AppUserEntity.findById(
                    it,
                ) ?: throw ValidationProblem(listOf(ValidationError("principal", "unknown_user")))
            }
        val group =
            groupId?.let {
                DirectoryGroupEntity.findById(it)
                    ?: throw ValidationProblem(listOf(ValidationError("principal", "unknown_group")))
            }
        val existing =
            SpaceGrantEntity
                .list("spaceId = ?1 and principalType = ?2", id, type)
                .firstOrNull { it.userId == userId && it.groupId == groupId }
        val grant =
            existing ?: SpaceGrantEntity().also {
                it.spaceId = id
                it.principalType = type
                it.userId = userId
                it.groupId = groupId
                it.createdBy = caller.userId
            }
        grant.level = request.level
        if (existing == null) grant.persist()
        db.flush()
        changes.publish(
            EntityType.SPACE_GRANT,
            grant.id,
            if (existing ==
                null
            ) {
                ChangeOperation.CREATED
            } else {
                ChangeOperation.UPDATED
            },
            id,
            caller.userId,
        )
        return grant.toDto(user, group)
    }

    @Transactional
    fun updateGrant(
        id: UUID,
        grantId: UUID,
        request: UpdateGrantRequest,
        caller: Caller,
    ): SpaceGrantDto {
        guards.space(id, caller, PermissionLevel.MANAGE)
        val grant = SpaceGrantEntity.findById(grantId)?.takeIf { it.spaceId == id } ?: throw NotFoundProblem("grant.not_found")
        grant.level = request.level
        db.flush()
        changes.publish(EntityType.SPACE_GRANT, grantId, ChangeOperation.UPDATED, id, caller.userId)
        return grant.toDto(grant.userId?.let { AppUserEntity.findById(it) }, grant.groupId?.let { DirectoryGroupEntity.findById(it) })
    }

    @Transactional
    fun deleteGrant(
        id: UUID,
        grantId: UUID,
        caller: Caller,
    ) {
        guards.space(id, caller, PermissionLevel.MANAGE)
        val grant = SpaceGrantEntity.findById(grantId)?.takeIf { it.spaceId == id } ?: throw NotFoundProblem("grant.not_found")
        grant.delete()
        db.flush()
        changes.publish(EntityType.SPACE_GRANT, grantId, ChangeOperation.DELETED, id, caller.userId)
    }
}
