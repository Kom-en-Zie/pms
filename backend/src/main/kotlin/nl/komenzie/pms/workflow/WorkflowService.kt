package nl.komenzie.pms.workflow

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.shared.workflow.CreateWorkflowRequest
import nl.komenzie.pms.shared.workflow.StageCategory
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

    internal fun load(
        id: UUID,
        caller: Caller,
        manage: Boolean,
    ): WorkflowEntity {
        val workflow = WorkflowEntity.findById(id) ?: throw NotFoundProblem("workflow.not_found")
        guards.definition(workflow.ownerSpaceId, caller, manage, "workflow.not_found")
        return workflow
    }

    internal fun requireValidStages(stages: List<StageEntity>) {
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

    internal fun publish(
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

    internal fun publishTask(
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
