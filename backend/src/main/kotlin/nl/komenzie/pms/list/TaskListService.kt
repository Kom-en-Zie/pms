package nl.komenzie.pms.list

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.property.ListPropertyId
import nl.komenzie.pms.property.PropertyDefinitionEntity
import nl.komenzie.pms.property.PropertyService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.ChangeWorkflowRequest
import nl.komenzie.pms.shared.list.CreateTaskListRequest
import nl.komenzie.pms.shared.list.MoveTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListValidation
import nl.komenzie.pms.shared.list.UpdateTaskListRequest
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.EffectiveProperties
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.UpdateListPropertyRequest
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.StageMapping
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.space.SpaceService
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskService
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class TaskListService(
    private val access: AccessService,
    private val guards: Guards,
    private val spaces: SpaceService,
    private val properties: PropertyService,
    private val tasks: TaskService,
    private val activity: ActivityService,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    @Transactional
    fun inSpace(
        spaceId: UUID,
        caller: Caller,
        includeArchived: Boolean,
        includeTemplates: Boolean,
    ): List<TaskListDto> {
        guards.space(spaceId, caller, PermissionLevel.VIEW)
        return TaskListEntity
            .list("spaceId = ?1 order by position", spaceId)
            .filter { (includeArchived || it.archivedAt == null) && (includeTemplates || !it.isTemplate) }
            .map { it.toDto() }
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): TaskListDto = guards.list(id, caller, PermissionLevel.VIEW).toDto()

    @Transactional
    fun create(
        spaceId: UUID,
        request: CreateTaskListRequest,
        caller: Caller,
    ): TaskListDto {
        request.validate().throwIfAny()
        val space = guards.space(spaceId, caller, PermissionLevel.EDIT)
        if (space.kind == SpaceKind.GLOBAL) throw ValidationProblem(listOf(ValidationError("spaceId", "global_space")))
        val template =
            request.templateId?.let { id ->
                guards.list(id.toJava(), caller, PermissionLevel.VIEW).takeIf { it.isTemplate }
                    ?: throw ValidationProblem(listOf(ValidationError("templateId", "not_a_template")))
            }
        val workflowId =
            request.workflowId?.toJava()
                ?: template?.workflowId
                ?: spaces.effective(spaceId, SpaceSettings.DEFAULT_WORKFLOW)?.toJava()
                ?: WellKnownIds.DEFAULT_WORKFLOW.toJava()
        requireUsableWorkflow(workflowId, spaceId)
        val siblings = TaskListEntity.list("spaceId", spaceId)
        val list =
            TaskListEntity().also {
                it.spaceId = spaceId
                it.kind = request.kind
                it.name = request.name.trim()
                it.description = request.description
                it.color = request.color
                it.icon = request.icon
                it.workflowId = workflowId
                it.startDate = request.startDate?.toJava()
                it.endDate = request.endDate?.toJava()
                it.isTemplate = request.isTemplate
                it.templateId = template?.id
                it.position = place(siblings, request.placement, { s -> s.id }, { s -> s.position }, { s, p -> s.position = p }).first
                it.createdBy = caller.userId
                it.updatedBy = caller.userId
            }
        list.persist()
        if (template != null) {
            val usable = properties.availableIn(spaceId).mapTo(HashSet()) { it.id.toJava() }
            ListPropertyEntity.list("id.listId", template.id).filter { it.id.propertyId in usable }.forEach { source ->
                ListPropertyEntity()
                    .also {
                        it.id = ListPropertyId(list.id, source.id.propertyId)
                        it.enabled = source.enabled
                        it.required = source.required
                        it.position = source.position
                    }.persist()
            }
            db.flush()
            tasks.copyTasks(template, list, caller)
        }
        db.flush()
        return publish(list, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateTaskListRequest,
        caller: Caller,
    ): TaskListDto {
        request.validate().throwIfAny()
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        checkVersion(list.version, request.expectedVersion)
        request.name?.let { list.name = it.trim() }
        request.description?.let { list.description = it }
        request.color?.let { list.color = it.value }
        request.icon?.let { list.icon = it.value }
        request.startDate?.let { list.startDate = it.value?.toJava() }
        request.endDate?.let { list.endDate = it.value?.toJava() }
        TaskListValidation.period(list.kind, list.startDate?.toShared(), list.endDate?.toShared()).throwIfAny()
        request.status?.takeIf { it != list.status }?.let { status ->
            if (list.kind == TaskListKind.SECTION) throw ValidationProblem(listOf(ValidationError("status", "section_has_no_status")))
            activity.record(
                ActivityTypes.LIST_STATUS_CHANGED,
                caller.userId,
                list.spaceId,
                list.id,
                data =
                    buildJsonObject {
                        put("from", list.status.name)
                        put("to", status.name)
                    },
            )
            list.status = status
            list.closedAt = if (status.isClosed) Instant.now() else null
        }
        request.isTemplate?.let { list.isTemplate = it }
        request.archived?.let { list.archivedAt = if (it) list.archivedAt ?: Instant.now() else null }
        list.updatedBy = caller.userId
        db.flush()
        return publish(list, ChangeOperation.UPDATED, caller)
    }

    /** Moves a list to another space. Its workflow and properties must be usable there. */
    @Transactional
    fun move(
        id: UUID,
        request: MoveTaskListRequest,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        val targetId = request.spaceId.toJava()
        val target = guards.space(targetId, caller, PermissionLevel.EDIT)
        if (target.kind == SpaceKind.GLOBAL) throw ValidationProblem(listOf(ValidationError("spaceId", "global_space")))
        val oldSpaceId = list.spaceId
        if (targetId != oldSpaceId) {
            val reachable = access.pathFromRoot(targetId).toSet()
            if (WorkflowEntity.findById(list.workflowId)!!.ownerSpaceId !in reachable) {
                throw ConflictProblem(
                    "list.workflow_not_available",
                    "The list's workflow is not available in that space; change the workflow first",
                )
            }
            val propertyOwners =
                ListPropertyEntity
                    .list(
                        "id.listId",
                        id,
                    ).map { PropertyDefinitionEntity.findById(it.id.propertyId!!)!!.ownerSpaceId }
            if (propertyOwners.any { it !in reachable }) {
                throw ConflictProblem("list.properties_not_available", "Some of the list's properties are not available in that space")
            }
        }
        val siblings = TaskListEntity.list("spaceId = ?1 and id <> ?2", targetId, id)
        val (position, renumbered) = place(siblings, request.placement, { it.id }, { it.position }, { s, p -> s.position = p })
        list.spaceId = targetId
        list.position = position
        list.updatedBy = caller.userId
        db.flush()
        if (oldSpaceId != targetId) changes.publish(EntityType.TASK_LIST, id, ChangeOperation.UPDATED, oldSpaceId, caller.userId)
        renumbered.forEach { publish(it, ChangeOperation.UPDATED, caller) }
        return publish(list, ChangeOperation.UPDATED, caller)
    }

    /** Switches the list to another workflow and moves every task to a stage of it. */
    @Transactional
    fun changeWorkflow(
        id: UUID,
        request: ChangeWorkflowRequest,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        val workflowId = request.workflowId.toJava()
        if (workflowId == list.workflowId) return list.toDto()
        requireUsableWorkflow(workflowId, list.spaceId)
        val targetStages = StageEntity.ofWorkflow(workflowId).filter { it.archivedAt == null }
        val mapping =
            StageMapping
                .map(
                    StageEntity.ofWorkflow(list.workflowId).map { it.toDto() },
                    WorkflowEntity.findById(workflowId)!!.toDto(targetStages),
                    request.stageMapping,
                ).mapKeys { it.key.toJava() }
                .mapValues { it.value.toJava() }
        val categories = targetStages.associate { it.id to it.category }
        val moved = TaskEntity.list("listId", id)
        moved.forEach {
            it.stageId = mapping.getValue(it.stageId)
            WorkflowService.applyCompletion(it, categories.getValue(it.stageId), caller.userId)
            it.updatedBy = caller.userId
        }
        list.workflowId = workflowId
        list.updatedBy = caller.userId
        db.flush()
        moved.forEach { tasks.publish(it, list.spaceId, ChangeOperation.UPDATED, caller) }
        return publish(list, ChangeOperation.UPDATED, caller)
    }

    // --- Properties ----------------------------------------------------------------------------

    /** The properties this list shows, in order. */
    @Transactional
    fun effectiveProperties(
        id: UUID,
        caller: Caller,
    ): List<EffectiveProperty> {
        val list = guards.list(id, caller, PermissionLevel.VIEW)
        return EffectiveProperties.forList(
            properties.availableIn(list.spaceId),
            ListPropertyEntity.list("id.listId", id).map { it.toDto() },
        )
    }

    @Transactional
    fun setProperty(
        id: UUID,
        propertyId: UUID,
        request: UpdateListPropertyRequest,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        if (properties.availableIn(list.spaceId).none { it.id.toJava() == propertyId }) {
            throw ValidationProblem(listOf(ValidationError("propertyId", "property_not_available")))
        }
        val row =
            ListPropertyEntity.findById(ListPropertyId(id, propertyId))
                ?: ListPropertyEntity().also {
                    it.id = ListPropertyId(id, propertyId)
                    it.persist()
                }
        row.enabled = request.enabled
        row.required = request.required
        row.position = request.position
        list.updatedAt = Instant.now()
        db.flush()
        return publish(list, ChangeOperation.UPDATED, caller)
    }

    /** Back to the property's default (shown if it applies to all lists, else not). */
    @Transactional
    fun resetProperty(
        id: UUID,
        propertyId: UUID,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        ListPropertyEntity.deleteById(ListPropertyId(id, propertyId))
        list.updatedAt = Instant.now()
        db.flush()
        return publish(list, ChangeOperation.UPDATED, caller)
    }

    /** Deletes the list and all its tasks. Needs MANAGE on the space; archive instead to keep it. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val list = TaskListEntity.findById(id) ?: throw NotFoundProblem("list.not_found")
        guards.space(list.spaceId, caller, PermissionLevel.MANAGE)
        TaskListEntity.update("templateId = null where templateId = ?1", id)
        list.delete()
        db.flush()
        changes.publish(EntityType.TASK_LIST, id, ChangeOperation.DELETED, list.spaceId, caller.userId)
    }

    private fun requireUsableWorkflow(
        workflowId: UUID,
        spaceId: UUID,
    ) {
        val workflow = WorkflowEntity.findById(workflowId)
        if (workflow == null || workflow.archivedAt != null || workflow.ownerSpaceId !in access.pathFromRoot(spaceId)) {
            throw ValidationProblem(listOf(ValidationError("workflowId", "workflow_not_available")))
        }
    }

    private fun publish(
        list: TaskListEntity,
        operation: ChangeOperation,
        caller: Caller,
    ): TaskListDto {
        val dto = list.toDto()
        changes.publish(
            EntityType.TASK_LIST,
            list.id,
            operation,
            list.spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(TaskListDto.serializer(), dto),
        )
        return dto
    }
}

fun TaskListEntity.toDto() =
    TaskListDto(
        id = id.toShared(),
        spaceId = spaceId.toShared(),
        kind = kind,
        name = name,
        description = description,
        color = color,
        icon = icon,
        workflowId = workflowId.toShared(),
        position = position,
        startDate = startDate?.toShared(),
        endDate = endDate?.toShared(),
        status = status,
        closedAt = closedAt?.toShared(),
        isTemplate = isTemplate,
        templateId = templateId?.toShared(),
        properties = ListPropertyEntity.list("id.listId", id).map { it.toDto() },
        archivedAt = archivedAt?.toShared(),
        version = version,
    )
