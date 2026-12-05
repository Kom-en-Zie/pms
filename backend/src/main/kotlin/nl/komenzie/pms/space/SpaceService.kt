package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.attachment.AttachmentEntity
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ProblemException
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.AuthenticatedSession
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.property.PropertyDefinitionEntity
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.MoveSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.space.UpdateSpaceRequest
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.workflow.WorkflowEntity
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class SpaceService(
    private val access: AccessService,
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Every space the user can see, with their effective level in each. */
    @Transactional
    fun visibleSpaces(session: AuthenticatedSession): List<SpaceDto> {
        val levels = access.levels(access.subjectOf(session))
        return SpaceEntity
            .listAll()
            .filter { it.id in levels }
            .sortedWith(compareBy({ it.parentId }, { it.position }, { it.name.lowercase() }))
            .map { it.toDto(levels[it.id]) }
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): SpaceDto = guards.space(id, caller, PermissionLevel.VIEW).toDto(guards.level(id, caller))

    @Transactional
    fun create(
        request: CreateSpaceRequest,
        session: AuthenticatedSession,
    ): SpaceDto {
        request.validate().throwIfAny()
        val parentId = request.parentId.toJava()
        val level = access.require(parentId, access.subjectOf(session), PermissionLevel.MANAGE)
        val name = request.name.trim()
        val siblings = SpaceEntity.list("parentId", parentId)
        requireUniqueName(siblings, name)
        val space =
            SpaceEntity().also {
                it.parentId = parentId
                it.kind = SpaceKind.SPACE
                it.name = name
                it.description = request.description
                it.color = request.color
                it.icon = request.icon
                it.position = (siblings.maxOfOrNull { s -> s.position } ?: 0.0) + 1.0
                it.createdBy = session.userId
                it.updatedBy = session.userId
            }
        space.persistAndFlush()
        // A new space inherits the parent's grants, so the creator's level carries over.
        val dto = space.toDto(level)
        publish(space, ChangeOperation.CREATED, session.userId)
        return dto
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateSpaceRequest,
        caller: Caller,
    ): SpaceDto {
        request.validate().throwIfAny()
        val space = guards.space(id, caller, PermissionLevel.MANAGE)
        checkVersion(space.version, request.expectedVersion)
        request.name?.trim()?.takeIf { it != space.name }?.let { name ->
            if (space.parentId != null) requireUniqueName(SpaceEntity.list("parentId = ?1 and id <> ?2", space.parentId!!, id), name)
            space.name = name
        }
        request.description?.let { space.description = it }
        request.color?.let { space.color = it.value }
        request.icon?.let { space.icon = it.value }
        request.archived?.let { archived ->
            if (space.kind == SpaceKind.GLOBAL) throw ValidationProblem(listOf(ValidationError("archived", "global_space")))
            space.archivedAt = if (archived) space.archivedAt ?: Instant.now() else null
        }
        space.updatedBy = caller.userId
        db.flush()
        publish(space, ChangeOperation.UPDATED, caller.userId)
        return space.toDto(guards.level(id, caller))
    }

    /**
     * Moves a space (with everything below it) to another parent. Refused when lists below it use
     * workflows or properties that would no longer be reachable from the new place.
     */
    @Transactional
    fun move(
        id: UUID,
        request: MoveSpaceRequest,
        caller: Caller,
    ): SpaceDto {
        val space = guards.space(id, caller, PermissionLevel.MANAGE)
        if (space.kind == SpaceKind.GLOBAL) throw ValidationProblem(listOf(ValidationError("parentId", "global_space")))
        val newParentId = request.parentId.toJava()
        guards.space(newParentId, caller, PermissionLevel.MANAGE)
        if (!access.snapshot().tree.canMove(id.toShared(), newParentId.toShared())) {
            throw ValidationProblem(listOf(ValidationError("parentId", "into_own_subtree")))
        }
        val oldParentId = space.parentId
        val subtree = access.subtree(id).toSet()
        val reachable = access.pathFromRoot(newParentId).toSet() + subtree
        val lists = TaskListEntity.list("spaceId in ?1", subtree)
        if (lists.any { WorkflowEntity.findById(it.workflowId)!!.ownerSpaceId !in reachable }) {
            throw ConflictProblem(
                "space.move_breaks_workflows",
                "Lists below this space use workflows that are not available at the new place",
            )
        }
        val listIds = lists.map { it.id }
        if (listIds.isNotEmpty()) {
            val propertyOwners =
                ListPropertyEntity.list("id.listId in ?1", listIds).map {
                    PropertyDefinitionEntity.findById(it.id.propertyId!!)!!.ownerSpaceId
                }
            if (propertyOwners.any { it !in reachable }) {
                throw ConflictProblem(
                    "space.move_breaks_properties",
                    "Lists below this space use properties that are not available at the new place",
                )
            }
        }
        val siblings = SpaceEntity.list("parentId = ?1 and id <> ?2", newParentId, id)
        requireUniqueName(siblings, space.name)
        val (position, renumbered) = place(siblings, request.placement, { it.id }, { it.position }, { s, p -> s.position = p })
        space.parentId = newParentId
        space.position = position
        space.updatedBy = caller.userId
        db.flush()
        publish(space, ChangeOperation.UPDATED, caller.userId)
        // People who could only see it through its old place should drop it.
        if (oldParentId != null && oldParentId != newParentId) {
            changes.publish(EntityType.SPACE, id, ChangeOperation.UPDATED, oldParentId, caller.userId)
        }
        renumbered.forEach { publish(it, ChangeOperation.UPDATED, caller.userId) }
        return space.toDto(guards.level(id, caller))
    }

    /** Deletes an empty space (no sub-spaces, lists, workflows, properties or files). */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val space = SpaceEntity.findById(id) ?: throw NotFoundProblem("space.not_found")
        if (space.kind == SpaceKind.GLOBAL) throw ConflictProblem("space.global", "The global space can't be deleted")
        guards.space(space.parentId!!, caller, PermissionLevel.MANAGE)
        val inUse =
            SpaceEntity.count("parentId", id) + TaskListEntity.count("spaceId", id) + WorkflowEntity.count("ownerSpaceId", id) +
                PropertyDefinitionEntity.count("ownerSpaceId", id) + AttachmentEntity.count("spaceId", id)
        if (inUse > 0) throw ConflictProblem("space.not_empty", "Move or delete everything in this space first, or archive it instead")
        space.delete()
        db.flush()
        changes.publish(EntityType.SPACE, id, ChangeOperation.DELETED, space.parentId, caller.userId)
    }

    private fun requireUniqueName(
        siblings: List<SpaceEntity>,
        name: String,
    ) {
        if (siblings.any { it.archivedAt == null && it.name.equals(name.trim(), ignoreCase = true) }) {
            throw ProblemException(Response.Status.CONFLICT, "space.name_taken", "A space with this name already exists here")
        }
    }

    private fun publish(
        space: SpaceEntity,
        operation: ChangeOperation,
        actorId: UUID,
    ) = changes.publish(
        entityType = EntityType.SPACE,
        entityId = space.id,
        operation = operation,
        spaceId = space.id,
        actorId = actorId,
        data = PmsJson.encodeToJsonElement(SpaceDto.serializer(), space.toDto(null)),
    )
}
