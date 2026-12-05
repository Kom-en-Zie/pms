package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.attachment.TaskAttachmentIndexer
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
import nl.komenzie.pms.property.PropertyValueChecker
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.EffectiveProperties
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskValidation
import nl.komenzie.pms.shared.task.UpdateTaskRequest
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.time.Instant
import java.util.UUID

/** Tasks themselves: listing, reading, creating, editing and deleting them. */
@ApplicationScoped
class TaskService(
    private val guards: Guards,
    private val mapper: TaskMapper,
    private val values: PropertyValueChecker,
    private val indexer: TaskAttachmentIndexer,
    private val activity: ActivityService,
    private val people: TaskPeopleService,
    private val publisher: TaskPublisher,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** All tasks of a list, subtasks included (clients build the tree from `parentTaskId`). */
    @Transactional
    fun inList(
        listId: UUID,
        caller: Caller,
        includeArchived: Boolean,
    ): List<TaskDto> {
        guards.list(listId, caller, PermissionLevel.VIEW)
        val tasks = TaskEntity.list("listId = ?1 order by position, number", listId).filter { includeArchived || it.archivedAt == null }
        return mapper.toDtos(tasks)
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): TaskDto = mapper.toDto(guards.task(id, caller, PermissionLevel.VIEW).task)

    @Transactional
    fun getByNumber(
        number: Long,
        caller: Caller,
    ): TaskDto {
        val task = TaskEntity.find("number", number).firstResult() ?: throw NotFoundProblem("task.not_found")
        return get(task.id, caller)
    }

    @Transactional
    fun create(
        listId: UUID,
        request: CreateTaskRequest,
        caller: Caller,
    ): TaskDto {
        request.validate().throwIfAny()
        val list = guards.list(listId, caller, PermissionLevel.EDIT)
        val stages = StageEntity.ofWorkflow(list.workflowId).filter { it.archivedAt == null }
        val stage =
            request.stageId?.let { requested ->
                stages.firstOrNull { it.id == requested.toJava() }
                    ?: throw ValidationProblem(listOf(ValidationError("stageId", "not_in_workflow")))
            } ?: stages.filter { it.category == StageCategory.NOT_STARTED }.minByOrNull { it.position } ?: stages.first()
        val parentId = request.parentTaskId?.toJava()
        if (parentId != null && TaskEntity.findById(parentId)?.listId != listId) {
            throw ValidationProblem(listOf(ValidationError("parentTaskId", "not_in_list")))
        }
        val assignees = request.assigneeIds.map { it.toJava() }.distinct()
        requireActiveUsers(assignees, "assigneeIds")
        val definitions = values.definitionsFor(list.spaceId)
        request.properties.forEach { (propertyId, value) ->
            values.check(definitions, propertyId.toJava(), value, "properties.$propertyId")
        }
        val required =
            EffectiveProperties
                .forList(definitions.values, ListPropertyEntity.list("id.listId", listId).map { it.toDto() })
                .filter { it.required }
        required.firstOrNull { it.definition.id !in request.properties }?.let {
            throw ValidationProblem(listOf(ValidationError("properties.${it.definition.id}", ValidationError.REQUIRED)))
        }

        val siblings = siblingsOf(listId, parentId, exclude = null)
        val task =
            TaskEntity().also {
                it.listId = listId
                it.parentTaskId = parentId
                it.stageId = stage.id
                it.title = request.title.trim()
                it.description = request.description
                it.priority = request.priority
                it.startDate = request.startDate?.toJava()
                it.startTime = request.startTime?.toJava()
                it.dueDate = request.dueDate?.toJava()
                it.dueTime = request.dueTime?.toJava()
                it.position = place(siblings, request.placement, { s -> s.id }, { s -> s.position }, { s, p -> s.position = p }).first
                it.createdBy = caller.userId
                it.updatedBy = caller.userId
                WorkflowService.applyCompletion(it, stage.category, caller.userId)
            }
        task.persist()
        assignees.forEach { addAssigneeRow(task.id, it) }
        (assignees + caller.userId).distinct().forEach { addWatcherRow(task.id, it) }
        request.properties.forEach { (propertyId, value) -> putValue(task.id, propertyId.toJava(), value, caller.userId) }
        db.flush()
        db.em.refresh(task)
        indexer.reindex(task.id)
        activity.record(ActivityTypes.TASK_CREATED, caller.userId, list.spaceId, listId, task.id)
        assignees.forEach { people.notifyAssigned(it, task, list, caller) }
        return publisher.publish(task, list.spaceId, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateTaskRequest,
        caller: Caller,
    ): TaskDto {
        request.validate().throwIfAny()
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        checkVersion(task.version, request.expectedVersion)
        request.title?.let { task.title = it.trim() }
        val descriptionChanged = request.description != null && request.description != task.description
        request.description?.let { task.description = it }
        request.priority?.let { task.priority = it.value }
        request.startDate?.let { task.startDate = it.value?.toJava() }
        request.startTime?.let { task.startTime = it.value?.toJava() }
        request.dueDate?.let { task.dueDate = it.value?.toJava() }
        request.dueTime?.let { task.dueTime = it.value?.toJava() }
        request.recurrenceRule?.let { task.recurrenceRule = it.value?.takeIf { rule -> rule.isNotBlank() } }
        request.archived?.let { task.archivedAt = if (it) task.archivedAt ?: Instant.now() else null }
        TaskValidation
            .times(task.startDate?.toShared(), task.startTime?.toShared(), task.dueDate?.toShared(), task.dueTime?.toShared())
            .throwIfAny()
        task.updatedBy = caller.userId
        db.flush()
        if (descriptionChanged) indexer.reindex(id)
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    /** Hard delete, with all subtasks. Archive instead to keep the history. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        val subtree = subtreeOf(task)
        task.delete()
        db.flush()
        subtree.forEach { changes.publish(EntityType.TASK, it, ChangeOperation.DELETED, list.spaceId, caller.userId) }
    }
}
