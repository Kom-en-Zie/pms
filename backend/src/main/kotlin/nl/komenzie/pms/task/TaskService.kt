package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.attachment.TaskAttachmentIndexer
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toJsonText
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.notification.NotificationService
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.property.PropertyValueChecker
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.property.EffectiveProperties
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.CreateRelationRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.MoveTaskRequest
import nl.komenzie.pms.shared.task.MyTaskDto
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.task.TaskValidation
import nl.komenzie.pms.shared.task.UpdateTaskRequest
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageMapping
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.space.SpaceEntity
import nl.komenzie.pms.user.AppUserEntity
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class TaskService(
    private val guards: Guards,
    private val mapper: TaskMapper,
    private val values: PropertyValueChecker,
    private val indexer: TaskAttachmentIndexer,
    private val activity: ActivityService,
    private val notifications: NotificationService,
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

    /**
     * Tasks assigned to the caller in lists they can see: open ones first by due date, then the
     * ones completed in the last week when [includeCompleted].
     */
    @Transactional
    fun assignedTo(
        caller: Caller,
        includeCompleted: Boolean,
    ): List<MyTaskDto> {
        val ids = TaskAssigneeEntity.list("id.userId", caller.userId).map { it.id.taskId!! }
        if (ids.isEmpty()) return emptyList()
        val recent = Instant.now().minus(java.time.Duration.ofDays(7))
        val tasks =
            TaskEntity
                .list("id in ?1 and archivedAt is null", ids)
                .filter { it.completedAt == null || (includeCompleted && it.completedAt!!.isAfter(recent)) }
        val lists = TaskListEntity.list("id in ?1", tasks.map { it.listId }.toSet().ifEmpty { setOf(UUID(0, 0)) }).associateBy { it.id }
        val visible = tasks.filter { task -> lists[task.listId]?.let { guards.level(it.spaceId, caller) } != null }
        val spaces =
            SpaceEntity
                .list(
                    "id in ?1",
                    lists.values
                        .map { it.spaceId }
                        .toSet()
                        .ifEmpty { setOf(UUID(0, 0)) },
                ).associateBy { it.id }
        val stages = StageEntity.list("id in ?1", visible.map { it.stageId }.toSet().ifEmpty { setOf(UUID(0, 0)) }).associateBy { it.id }
        val workflowStages =
            StageEntity
                .list(
                    "workflowId in ?1 and archivedAt is null",
                    lists.values
                        .map { it.workflowId }
                        .toSet()
                        .ifEmpty { setOf(UUID(0, 0)) },
                ).groupBy { it.workflowId }
                .mapValues { (_, all) -> all.sortedBy { it.position }.map { it.toDto() } }
        val dtos = mapper.toDtos(visible).associateBy { it.id.toJava() }
        return visible
            .sortedWith(
                compareBy(
                    { it.completedAt != null },
                    { it.dueDate ?: java.time.LocalDate.MAX },
                    { it.priority?.ordinal ?: 9 },
                    { it.number },
                ),
            ).map { task ->
                val list = lists.getValue(task.listId)
                MyTaskDto(
                    task = dtos.getValue(task.id),
                    listName = list.name,
                    spaceId = list.spaceId.toShared(),
                    spaceName = spaces[list.spaceId]?.name ?: "",
                    stage = stages.getValue(task.stageId).toDto(),
                    stages = workflowStages[list.workflowId].orEmpty(),
                )
            }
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
        assignees.forEach { notifyAssigned(it, task, list, caller) }
        return publish(task, list.spaceId, ChangeOperation.CREATED, caller)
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
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    /**
     * Moves a task (with its subtasks) to another list and/or parent. When the new list uses
     * another workflow, the stages of the whole subtree are remapped by category.
     */
    @Transactional
    fun move(
        id: UUID,
        request: MoveTaskRequest,
        caller: Caller,
    ): TaskDto {
        val (task, fromList) = guards.task(id, caller, PermissionLevel.EDIT)
        val toList =
            request.listId
                ?.toJava()
                ?.takeIf { it != fromList.id }
                ?.let { guards.list(it, caller, PermissionLevel.EDIT) } ?: fromList
        val listChanged = toList.id != fromList.id
        val requestedParent = request.parentTaskId
        val newParentId =
            when {
                requestedParent != null -> requestedParent.value?.toJava()
                listChanged -> null
                else -> task.parentTaskId
            }
        val subtree = subtreeOf(task)
        if (newParentId != null) {
            if (newParentId in subtree) throw ValidationProblem(listOf(ValidationError("parentTaskId", "into_own_subtree")))
            val parent =
                TaskEntity.findById(newParentId) ?: throw ValidationProblem(listOf(ValidationError("parentTaskId", "unknown_task")))
            if (parent.listId != toList.id) throw ValidationProblem(listOf(ValidationError("parentTaskId", "not_in_list")))
        }
        val siblings = siblingsOf(toList.id, newParentId, exclude = id)
        val (position, renumbered) = place(siblings, request.placement, { it.id }, { it.position }, { s, p -> s.position = p })

        if (!listChanged) {
            task.parentTaskId = newParentId
            task.position = position
            task.updatedBy = caller.userId
            db.flush()
        } else {
            val fromStages = StageEntity.ofWorkflow(fromList.workflowId)
            val toStages = StageEntity.ofWorkflow(toList.workflowId)
            val mapping =
                if (fromList.workflowId == toList.workflowId) {
                    emptyMap()
                } else {
                    val target = WorkflowEntity.findById(toList.workflowId)!!.toDto(toStages)
                    StageMapping.map(fromStages.map { it.toDto() }, target).mapKeys { it.key.toJava() }.mapValues { it.value.toJava() }
                }
            db.flush()
            // One statement, so the database cascades the new list to the whole subtree.
            db.em
                .createNativeQuery(
                    "update task set list_id = ?1, parent_task_id = ?2, position = ?3, version = version + 1, updated_at = now(), updated_by = ?4 where id = ?5",
                ).setParameter(1, toList.id)
                .setParameter(2, newParentId)
                .setParameter(3, position)
                .setParameter(4, caller.userId)
                .setParameter(5, id)
                .executeUpdate()
            db.em.clear()
            val moved = TaskEntity.list("id in ?1", subtree)
            val categories = toStages.associate { it.id to it.category }
            for (each in moved) {
                mapping[each.stageId]?.let { each.stageId = it }
                WorkflowService.applyCompletion(each, categories.getValue(each.stageId), caller.userId)
            }
            db.flush()
            activity.record(
                ActivityTypes.TASK_MOVED,
                caller.userId,
                toList.spaceId,
                toList.id,
                id,
                buildJsonObject {
                    put("from", fromList.id.toString())
                    put("to", toList.id.toString())
                },
            )
            moved.filter { it.id != id }.forEach { publish(it, toList.spaceId, ChangeOperation.UPDATED, caller) }
            if (fromList.spaceId !=
                toList.spaceId
            ) {
                changes.publish(EntityType.TASK, id, ChangeOperation.UPDATED, fromList.spaceId, caller.userId)
            }
        }
        renumbered.forEach { publish(it, toList.spaceId, ChangeOperation.UPDATED, caller) }
        return publish(TaskEntity.findById(id)!!, toList.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun changeStage(
        id: UUID,
        stageId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        val stage =
            StageEntity.findById(stageId)?.takeIf { it.workflowId == list.workflowId && it.archivedAt == null }
                ?: throw ValidationProblem(listOf(ValidationError("stageId", "not_in_workflow")))
        if (stage.id == task.stageId) return mapper.toDto(task)
        val from = task.stageId
        task.stageId = stage.id
        WorkflowService.applyCompletion(task, stage.category, caller.userId)
        task.updatedBy = caller.userId
        db.flush()
        activity.record(
            ActivityTypes.TASK_STAGE_CHANGED,
            caller.userId,
            list.spaceId,
            list.id,
            id,
            buildJsonObject {
                put("from", from.toString())
                put("to", stage.id.toString())
            },
        )
        // Watchers hear about deliberate stage changes. Bulk remaps (moving a list to another
        // workflow, deleting a stage) don't notify, to avoid a flood of notifications.
        val data =
            buildJsonObject {
                put("title", task.title)
                put("fromStageId", from.toString())
                put("toStageId", stage.id.toString())
                put("stageName", stage.name)
                put("category", stage.category.name)
            }
        TaskWatcherEntity.list("id.taskId", id).forEach { watcher ->
            notifications.notify(watcher.id.userId!!, NotificationTypes.TASK_STAGE_CHANGED, caller.userId, list.spaceId, id, data)
        }
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun addAssignee(
        id: UUID,
        userId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        requireActiveUsers(listOf(userId), "userId")
        if (TaskAssigneeEntity.findById(TaskUserId(id, userId)) == null) {
            addAssigneeRow(id, userId)
            addWatcherRow(id, userId)
            db.flush()
            activity.record(ActivityTypes.TASK_ASSIGNEE_ADDED, caller.userId, list.spaceId, list.id, id, userData(userId))
            notifyAssigned(userId, task, list, caller)
        }
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun removeAssignee(
        id: UUID,
        userId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        if (TaskAssigneeEntity.deleteById(TaskUserId(id, userId))) {
            db.flush()
            activity.record(ActivityTypes.TASK_ASSIGNEE_REMOVED, caller.userId, list.spaceId, list.id, id, userData(userId))
        }
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    /** Anyone who can see a task can (un)watch it themselves; changing others needs EDIT. */
    @Transactional
    fun setWatching(
        id: UUID,
        userId: UUID,
        watching: Boolean,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, if (userId == caller.userId) PermissionLevel.VIEW else PermissionLevel.EDIT)
        if (watching) {
            requireActiveUsers(listOf(userId), "userId")
            addWatcherRow(id, userId)
        } else {
            TaskWatcherEntity.deleteById(TaskUserId(id, userId))
        }
        db.flush()
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun setProperty(
        id: UUID,
        propertyId: UUID,
        value: PropertyValue,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        values.check(values.definitionsFor(list.spaceId), propertyId, value, "value")
        val previous = TaskPropertyValueEntity.findById(TaskPropertyValueId(id, propertyId))?.value
        putValue(id, propertyId, value, caller.userId)
        task.updatedBy = caller.userId
        task.updatedAt = Instant.now()
        db.flush()
        indexer.reindex(id)
        activity.record(
            ActivityTypes.TASK_PROPERTY_CHANGED,
            caller.userId,
            list.spaceId,
            list.id,
            id,
            buildJsonObject {
                put("propertyId", propertyId.toString())
                put("from", previous?.let { PmsJson.parseToJsonElement(it) } ?: kotlinx.serialization.json.JsonNull)
                put("to", PmsJson.encodeToJsonElement(PropertyValue.serializer(), value))
            },
        )
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun clearProperty(
        id: UUID,
        propertyId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        if (ListPropertyEntity
                .findById(
                    nl.komenzie.pms.property
                        .ListPropertyId(list.id, propertyId),
                )?.let { it.enabled && it.required } ==
            true
        ) {
            throw ValidationProblem(listOf(ValidationError("value", ValidationError.REQUIRED)))
        }
        if (TaskPropertyValueEntity.deleteById(TaskPropertyValueId(id, propertyId))) {
            task.updatedAt = Instant.now()
            db.flush()
            indexer.reindex(id)
        }
        return publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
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

    // --- Relations -----------------------------------------------------------------------------

    /** Relations from and to the task, limited to tasks the caller can see. */
    @Transactional
    fun relations(
        id: UUID,
        caller: Caller,
    ): List<TaskRelationDto> {
        guards.task(id, caller, PermissionLevel.VIEW)
        return TaskRelationEntity
            .list("fromTaskId = ?1 or toTaskId = ?1", id)
            .filter { canSee(if (it.fromTaskId == id) it.toTaskId else it.fromTaskId, caller) }
            .map { it.toDto() }
    }

    @Transactional
    fun addRelation(
        id: UUID,
        request: CreateRelationRequest,
        caller: Caller,
    ): TaskRelationDto {
        val source = guards.task(id, caller, PermissionLevel.EDIT)
        val targetId = request.toTaskId.toJava()
        if (targetId == id) throw ValidationProblem(listOf(ValidationError("toTaskId", "same_task")))
        guards.task(targetId, caller, PermissionLevel.VIEW)
        if (TaskRelationEntity.count("fromTaskId = ?1 and toTaskId = ?2 and type = ?3", id, targetId, request.type) > 0) {
            throw ConflictProblem("relation.exists", "These tasks are already related this way")
        }
        val relation =
            TaskRelationEntity().also {
                it.fromTaskId = id
                it.toTaskId = targetId
                it.type = request.type
                it.createdBy = caller.userId
            }
        relation.persist()
        db.flush()
        changes.publish(
            EntityType.TASK_RELATION,
            relation.id,
            ChangeOperation.CREATED,
            source.spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(TaskRelationDto.serializer(), relation.toDto()),
        )
        return relation.toDto()
    }

    @Transactional
    fun deleteRelation(
        id: UUID,
        relationId: UUID,
        caller: Caller,
    ) {
        val source = guards.task(id, caller, PermissionLevel.EDIT)
        val relation =
            TaskRelationEntity.findById(relationId)?.takeIf { it.fromTaskId == id || it.toTaskId == id }
                ?: throw NotFoundProblem("relation.not_found")
        relation.delete()
        db.flush()
        changes.publish(EntityType.TASK_RELATION, relationId, ChangeOperation.DELETED, source.spaceId, caller.userId)
    }

    // --- Used by other services ----------------------------------------------------------------

    /**
     * Copies a task tree into another list (project templates). Stages map by category; values are
     * copied for properties usable in the target space. Returns the number of copied tasks.
     */
    @Transactional(Transactional.TxType.MANDATORY)
    fun copyTasks(
        source: TaskListEntity,
        target: TaskListEntity,
        caller: Caller,
    ): Int {
        val tasks = TaskEntity.list("listId = ?1 and archivedAt is null", source.id)
        if (tasks.isEmpty()) return 0
        val targetStages = StageEntity.ofWorkflow(target.workflowId).filter { it.archivedAt == null }
        val stageMap =
            StageMapping
                .map(
                    StageEntity.ofWorkflow(source.workflowId).map { it.toDto() },
                    WorkflowEntity.findById(target.workflowId)!!.toDto(targetStages),
                ).mapKeys { it.key.toJava() }
                .mapValues { it.value.toJava() }
        val categories = targetStages.associate { it.id to it.category }
        val definitions = values.definitionsFor(target.spaceId)
        val valuesByTask = TaskPropertyValueEntity.list("id.taskId in ?1", tasks.map { it.id }).groupBy { it.id.taskId!! }
        val copies = HashMap<UUID, UUID>()
        // Parents before children.
        val byParent = tasks.groupBy { it.parentTaskId }
        val ordered = ArrayList<TaskEntity>()
        val queue = ArrayDeque(byParent[null].orEmpty())
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            ordered += next
            byParent[next.id]?.let(queue::addAll)
        }
        for (original in ordered) {
            val copy =
                TaskEntity().also {
                    it.listId = target.id
                    it.parentTaskId = original.parentTaskId?.let(copies::get)
                    it.stageId = stageMap.getValue(original.stageId)
                    it.title = original.title
                    it.description = original.description
                    it.priority = original.priority
                    it.position = original.position
                    it.recurrenceRule = original.recurrenceRule
                    it.createdBy = caller.userId
                    it.updatedBy = caller.userId
                    WorkflowService.applyCompletion(it, categories.getValue(it.stageId), caller.userId)
                }
            copy.persist()
            copies[original.id] = copy.id
            addWatcherRow(copy.id, caller.userId)
            valuesByTask[original.id].orEmpty().filter { it.id.propertyId in definitions }.forEach { value ->
                TaskPropertyValueEntity()
                    .also {
                        it.id = TaskPropertyValueId(copy.id, value.id.propertyId)
                        it.value = value.value
                        it.updatedBy = caller.userId
                    }.persist()
            }
            db.flush()
        }
        copies.values.forEach { indexer.reindex(it) }
        return copies.size
    }

    fun publish(
        task: TaskEntity,
        spaceId: UUID,
        operation: ChangeOperation,
        caller: Caller,
    ): TaskDto {
        val dto = mapper.toDto(task)
        changes.publish(EntityType.TASK, task.id, operation, spaceId, caller.userId, PmsJson.encodeToJsonElement(TaskDto.serializer(), dto))
        return dto
    }

    // --- Helpers -------------------------------------------------------------------------------

    private fun canSee(
        taskId: UUID,
        caller: Caller,
    ): Boolean = runCatching { guards.task(taskId, caller, PermissionLevel.VIEW) }.isSuccess

    /** The task and all tasks below it. */
    private fun subtreeOf(task: TaskEntity): Set<UUID> {
        val children = TaskEntity.list("listId", task.listId).groupBy({ it.parentTaskId }, { it.id })
        val result = LinkedHashSet<UUID>()
        val queue = ArrayDeque(listOf(task.id))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            if (result.add(next)) children[next]?.let(queue::addAll)
        }
        return result
    }

    private fun siblingsOf(
        listId: UUID,
        parentId: UUID?,
        exclude: UUID?,
    ): List<TaskEntity> {
        val siblings =
            if (parentId ==
                null
            ) {
                TaskEntity.list("listId = ?1 and parentTaskId is null", listId)
            } else {
                TaskEntity.list("parentTaskId", parentId)
            }
        return siblings.filter { it.id != exclude }
    }

    private fun requireActiveUsers(
        ids: List<UUID>,
        field: String,
    ) {
        if (ids.isNotEmpty() && AppUserEntity.count("id in ?1 and isActive = true", ids.toSet()) != ids.toSet().size.toLong()) {
            throw ValidationProblem(listOf(ValidationError(field, "unknown_user")))
        }
    }

    private fun addAssigneeRow(
        taskId: UUID,
        userId: UUID,
    ) {
        if (TaskAssigneeEntity.findById(TaskUserId(taskId, userId)) == null) {
            TaskAssigneeEntity().also { it.id = TaskUserId(taskId, userId) }.persist()
        }
    }

    private fun addWatcherRow(
        taskId: UUID,
        userId: UUID,
    ) {
        if (TaskWatcherEntity.findById(TaskUserId(taskId, userId)) == null) {
            TaskWatcherEntity().also { it.id = TaskUserId(taskId, userId) }.persist()
        }
    }

    private fun putValue(
        taskId: UUID,
        propertyId: UUID,
        value: PropertyValue,
        actorId: UUID,
    ) {
        val row =
            TaskPropertyValueEntity.findById(TaskPropertyValueId(taskId, propertyId))
                ?: TaskPropertyValueEntity().also {
                    it.id = TaskPropertyValueId(taskId, propertyId)
                    it.value = "null"
                    it.persist()
                }
        row.value = PropertyValue.serializer().toJsonText(value)
        row.updatedAt = Instant.now()
        row.updatedBy = actorId
    }

    private fun notifyAssigned(
        userId: UUID,
        task: TaskEntity,
        list: TaskListEntity,
        caller: Caller,
    ) = notifications.notify(
        userId,
        NotificationTypes.TASK_ASSIGNED,
        caller.userId,
        list.spaceId,
        task.id,
        buildJsonObject { put("title", JsonPrimitive(task.title)) },
    )

    private fun userData(userId: UUID) = buildJsonObject { put("userId", userId.toString()) }
}
