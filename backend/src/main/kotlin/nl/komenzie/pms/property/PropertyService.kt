package nl.komenzie.pms.property

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.CreatePropertyRequest
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.UpdatePropertyRequest
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPropertyValueEntity
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class PropertyService(
    private val access: AccessService,
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Properties usable in a space: owned by it or one of its ancestors. */
    @Transactional
    fun available(
        spaceId: UUID,
        caller: Caller,
        includeArchived: Boolean,
    ): List<PropertyDefinitionDto> {
        guards.space(spaceId, caller, PermissionLevel.VIEW)
        return availableIn(spaceId, includeArchived)
    }

    /** Without permission checks, for other services that already checked. */
    @Transactional
    fun availableIn(
        spaceId: UUID,
        includeArchived: Boolean = false,
    ): List<PropertyDefinitionDto> {
        val path = access.pathFromRoot(spaceId)
        val definitions = PropertyDefinitionEntity.list("ownerSpaceId in ?1", path).filter { includeArchived || it.archivedAt == null }
        val options = optionsOf(definitions.map { it.id })
        return definitions
            .sortedWith(compareBy({ path.indexOf(it.ownerSpaceId) }, { it.position }, { it.name.lowercase() }))
            .map { it.toDto(options[it.id].orEmpty()) }
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): PropertyDefinitionDto = load(id, caller, manage = false).let { it.toDto(optionsOf(listOf(id))[id].orEmpty()) }

    @Transactional
    fun create(
        spaceId: UUID,
        request: CreatePropertyRequest,
        caller: Caller,
    ): PropertyDefinitionDto {
        request.validate().throwIfAny()
        guards.space(spaceId, caller, PermissionLevel.MANAGE)
        val siblings = PropertyDefinitionEntity.list("ownerSpaceId", spaceId)
        requireUniqueName(siblings, request.name)
        val property =
            PropertyDefinitionEntity().also {
                it.ownerSpaceId = spaceId
                it.name = request.name.trim()
                it.description = request.description
                it.type = request.type
                it.config = request.config.toString()
                it.appliesToAllLists = request.appliesToAllLists
                it.position = (siblings.maxOfOrNull { p -> p.position } ?: 0.0) + 1.0
                it.createdBy = caller.userId
                it.updatedBy = caller.userId
            }
        property.persist()
        request.options.forEachIndexed { i, option ->
            PropertyOptionEntity()
                .also {
                    it.propertyId = property.id
                    it.label = option.label.trim()
                    it.color = option.color
                    it.position = (i + 1).toDouble()
                }.persist()
        }
        db.flush()
        return publish(property, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdatePropertyRequest,
        caller: Caller,
    ): PropertyDefinitionDto {
        request.validate().throwIfAny()
        val property = load(id, caller, manage = true)
        checkVersion(property.version, request.expectedVersion)
        request.name?.trim()?.takeIf { it != property.name }?.let {
            requireUniqueName(PropertyDefinitionEntity.list("ownerSpaceId = ?1 and id <> ?2", property.ownerSpaceId, id), it)
            property.name = it
        }
        request.description?.let { property.description = it }
        request.config?.let { property.config = it.toString() }
        request.appliesToAllLists?.let { property.appliesToAllLists = it }
        request.archived?.let { property.archivedAt = if (it) property.archivedAt ?: Instant.now() else null }
        property.updatedBy = caller.userId
        db.flush()
        return publish(property, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun move(
        id: UUID,
        placement: Placement,
        caller: Caller,
    ): PropertyDefinitionDto {
        val property = load(id, caller, manage = true)
        val siblings = PropertyDefinitionEntity.list("ownerSpaceId = ?1 and id <> ?2", property.ownerSpaceId, id)
        property.position = place(siblings, placement, { it.id }, { it.position }, { p, v -> p.position = v }).first
        db.flush()
        return publish(property, ChangeOperation.UPDATED, caller)
    }

    /** Deletes the property and all its values. Archive it instead to keep the values. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val property = load(id, caller, manage = true)
        val affected = TaskPropertyValueEntity.list("id.propertyId", id).map { it.id.taskId!! }
        property.delete()
        db.flush()
        changes.publish(EntityType.PROPERTY_DEFINITION, id, ChangeOperation.DELETED, property.ownerSpaceId, caller.userId)
        publishTasks(affected, caller)
    }

    internal fun load(
        id: UUID,
        caller: Caller,
        manage: Boolean,
    ): PropertyDefinitionEntity {
        val property = PropertyDefinitionEntity.findById(id) ?: throw NotFoundProblem("property.not_found")
        guards.definition(property.ownerSpaceId, caller, manage, "property.not_found")
        return property
    }

    internal fun optionsOf(propertyIds: List<UUID>): Map<UUID, List<PropertyOptionEntity>> =
        if (propertyIds.isEmpty()) emptyMap() else PropertyOptionEntity.list("propertyId in ?1", propertyIds).groupBy { it.propertyId }

    private fun requireUniqueName(
        siblings: List<PropertyDefinitionEntity>,
        name: String,
    ) {
        if (siblings.any { it.archivedAt == null && it.name.equals(name.trim(), ignoreCase = true) }) {
            throw ConflictProblem("property.name_taken", "A property with this name already exists in this space")
        }
    }

    internal fun publish(
        property: PropertyDefinitionEntity,
        operation: ChangeOperation,
        caller: Caller,
    ): PropertyDefinitionDto {
        val dto = property.toDto(optionsOf(listOf(property.id))[property.id].orEmpty())
        changes.publish(
            EntityType.PROPERTY_DEFINITION,
            property.id,
            operation,
            property.ownerSpaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(PropertyDefinitionDto.serializer(), dto),
        )
        return dto
    }

    internal fun publishTasks(
        taskIds: List<UUID>,
        caller: Caller,
    ) {
        for (taskId in taskIds.distinct()) {
            val task = TaskEntity.findById(taskId) ?: continue
            changes.publish(EntityType.TASK, taskId, ChangeOperation.UPDATED, TaskListEntity.findById(task.listId)!!.spaceId, caller.userId)
        }
    }
}
