package nl.komenzie.pms.workflow

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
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
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.CreateStageRequest
import nl.komenzie.pms.shared.workflow.CreateWorkflowRequest
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateWorkflowRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import nl.komenzie.pms.shared.workflow.WorkflowValidation
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.space.SpaceSettingEntity
import nl.komenzie.pms.task.TaskEntity
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class WorkflowService(
    private val access: AccessService,
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Workflows usable in a space: owned by it or one of its ancestors. */
    @Transactional
    fun available(
        spaceId: UUID,
        caller: Caller,
        includeArchived: Boolean,
    ): List<WorkflowDto> {
        guards.space(spaceId, caller, PermissionLevel.VIEW)
        val path = access.pathFromRoot(spaceId)
        return WorkflowEntity
            .list("ownerSpaceId in ?1", path)
            .filter { includeArchived || it.archivedAt == null }
            .sortedWith(compareBy({ path.indexOf(it.ownerSpaceId) }, { it.position }, { it.name.lowercase() }))
            .map { it.toDto(StageEntity.ofWorkflow(it.id)) }
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): WorkflowDto {
        val workflow = load(id, caller, manage = false)
        return workflow.toDto(StageEntity.ofWorkflow(id))
    }

    @Transactional
    fun create(
        spaceId: UUID,
        request: CreateWorkflowRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        guards.space(spaceId, caller, PermissionLevel.MANAGE)
        val siblings = WorkflowEntity.list("ownerSpaceId", spaceId)
        requireUniqueName(siblings, request.name)
        val workflow =
            WorkflowEntity().also {
                it.ownerSpaceId = spaceId
                it.name = request.name.trim()
                it.description = request.description
                it.position = (siblings.maxOfOrNull { w -> w.position } ?: 0.0) + 1.0
                it.createdBy = caller.userId
                it.updatedBy = caller.userId
            }
        workflow.persist()
        val stages =
            request.stages.mapIndexed { i, input ->
                StageEntity()
                    .also {
                        it.workflowId = workflow.id
                        it.name = input.name.trim()
                        it.category = input.category
                        it.color = input.color
                        it.position = (i + 1).toDouble()
                    }.also { it.persist() }
            }
        db.flush()
        return publish(workflow, stages, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateWorkflowRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        val workflow = load(id, caller, manage = true)
        checkVersion(workflow.version, request.expectedVersion)
        request.name?.trim()?.takeIf { it != workflow.name }?.let {
            requireUniqueName(WorkflowEntity.list("ownerSpaceId = ?1 and id <> ?2", workflow.ownerSpaceId, id), it)
            workflow.name = it
        }
        request.description?.let { workflow.description = it }
        request.archived?.let { archived ->
            if (archived &&
                isDefaultSomewhere(id)
            ) {
                throw ConflictProblem("workflow.is_default", "This workflow is a default workflow; choose another default first")
            }
            workflow.archivedAt = if (archived) workflow.archivedAt ?: Instant.now() else null
        }
        workflow.updatedBy = caller.userId
        db.flush()
        return publish(workflow, StageEntity.ofWorkflow(id), ChangeOperation.UPDATED, caller)
    }

    /** Deletes a workflow that no list uses and that is nobody's default. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val workflow = load(id, caller, manage = true)
        if (TaskListEntity.count("workflowId", id) > 0) throw ConflictProblem("workflow.in_use", "Lists still use this workflow")
        if (isDefaultSomewhere(
                id,
            )
        ) {
            throw ConflictProblem("workflow.is_default", "This workflow is a default workflow; choose another default first")
        }
        workflow.delete()
        db.flush()
        changes.publish(EntityType.WORKFLOW, id, ChangeOperation.DELETED, workflow.ownerSpaceId, caller.userId)
    }

    // --- Stages --------------------------------------------------------------------------------

    @Transactional
    fun addStage(
        id: UUID,
        request: CreateStageRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        val workflow = load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        requireUniqueStageName(stages, request.name)
        val (position, _) = place(stages, request.placement, { it.id }, { it.position }, { s, p -> s.position = p })
        StageEntity()
            .also {
                it.workflowId = id
                it.name = request.name.trim()
                it.category = request.category
                it.color = request.color
                it.position = position
            }.persist()
        db.flush()
        return publish(workflow, StageEntity.ofWorkflow(id), ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun updateStage(
        id: UUID,
        stageId: UUID,
        request: UpdateStageRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        val workflow = load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        val stage = stages.firstOrNull { it.id == stageId } ?: throw NotFoundProblem("stage.not_found")
        request.name?.trim()?.takeIf { it != stage.name }?.let {
            requireUniqueStageName(stages - stage, it)
            stage.name = it
        }
        request.color?.let { stage.color = it.value }
        request.archived?.let { archived ->
            if (archived && TaskEntity.count("stageId", stageId) > 0) {
                throw ConflictProblem("stage.in_use", "Tasks are in this stage; delete it with a target stage instead")
            }
            stage.archivedAt = if (archived) stage.archivedAt ?: Instant.now() else null
        }
        val changedTasks =
            request.category
                ?.takeIf { it != stage.category }
                ?.let { category ->
                    stage.category = category
                    // Tasks in this stage are now (not) completed.
                    TaskEntity.list("stageId", stageId).onEach { applyCompletion(it, category, caller.userId) }
                }.orEmpty()
        requireValidStages(stages)
        stage.updatedAt = Instant.now()
        db.flush()
        changedTasks.forEach { publishTask(it, caller) }
        return publish(workflow, stages, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun moveStage(
        id: UUID,
        stageId: UUID,
        placement: Placement,
        caller: Caller,
    ): WorkflowDto {
        val workflow = load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        val stage = stages.firstOrNull { it.id == stageId } ?: throw NotFoundProblem("stage.not_found")
        val (position, _) = place(stages - stage, placement, { it.id }, { it.position }, { s, p -> s.position = p })
        stage.position = position
        db.flush()
        return publish(workflow, StageEntity.ofWorkflow(id), ChangeOperation.UPDATED, caller)
    }

    /** Deletes a stage. Tasks in it move to [moveTasksTo] (required when there are any). */
    @Transactional
    fun deleteStage(
        id: UUID,
        stageId: UUID,
        moveTasksTo: UUID?,
        caller: Caller,
    ): WorkflowDto {
        val workflow = load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        val stage = stages.firstOrNull { it.id == stageId } ?: throw NotFoundProblem("stage.not_found")
        val tasks = TaskEntity.list("stageId", stageId)
        if (tasks.isNotEmpty()) {
            val target =
                stages.firstOrNull { it.id == moveTasksTo && it.id != stageId && it.archivedAt == null }
                    ?: throw ValidationProblem(listOf(ValidationError("moveTasksTo", ValidationError.REQUIRED)))
            tasks.forEach {
                it.stageId = target.id
                applyCompletion(it, target.category, caller.userId)
            }
        }
        requireValidStages(stages - stage)
        db.flush()
        stage.delete()
        db.flush()
        tasks.forEach { publishTask(it, caller) }
        return publish(workflow, stages - stage, ChangeOperation.UPDATED, caller)
    }

    private fun load(
        id: UUID,
        caller: Caller,
        manage: Boolean,
    ): WorkflowEntity {
        val workflow = WorkflowEntity.findById(id) ?: throw NotFoundProblem("workflow.not_found")
        guards.definition(workflow.ownerSpaceId, caller, manage, "workflow.not_found")
        return workflow
    }

    private fun requireValidStages(stages: List<StageEntity>) {
        val active = stages.filter { it.archivedAt == null }.map { it.name to it.category }
        WorkflowValidation.validateStages(active).throwIfAny()
    }

    private fun isDefaultSomewhere(id: UUID): Boolean =
        SpaceSettingEntity.list("id.key", SpaceSettings.DEFAULT_WORKFLOW.key).any {
            it.value.trim('"') ==
                id.toString()
        }

    private fun requireUniqueName(
        siblings: List<WorkflowEntity>,
        name: String,
    ) {
        if (siblings.any { it.archivedAt == null && it.name.equals(name.trim(), ignoreCase = true) }) {
            throw ConflictProblem("workflow.name_taken", "A workflow with this name already exists in this space")
        }
    }

    private fun requireUniqueStageName(
        stages: List<StageEntity>,
        name: String,
    ) {
        if (stages.any { it.archivedAt == null && it.name.equals(name.trim(), ignoreCase = true) }) {
            throw ConflictProblem("stage.name_taken", "This workflow already has a stage with this name")
        }
    }

    private fun publish(
        workflow: WorkflowEntity,
        stages: List<StageEntity>,
        operation: ChangeOperation,
        caller: Caller,
    ): WorkflowDto {
        val dto = workflow.toDto(stages)
        changes.publish(
            EntityType.WORKFLOW,
            workflow.id,
            operation,
            workflow.ownerSpaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(WorkflowDto.serializer(), dto),
        )
        return dto
    }

    private fun publishTask(
        task: TaskEntity,
        caller: Caller,
    ) = changes.publish(EntityType.TASK, task.id, ChangeOperation.UPDATED, TaskListEntity.findById(task.listId)!!.spaceId, caller.userId)

    companion object {
        /** Keeps `completedAt` in line with the stage category. */
        fun applyCompletion(
            task: TaskEntity,
            category: StageCategory,
            actorId: UUID,
        ) {
            if (category.isClosed && task.completedAt == null) {
                task.completedAt = Instant.now()
                task.completedBy = actorId
            } else if (!category.isClosed) {
                task.completedAt = null
                task.completedBy = null
            }
        }
    }
}
