package nl.komenzie.pms.workflow

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.CreateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import nl.komenzie.pms.task.TaskEntity
import java.time.Instant
import java.util.UUID

/** The stages of a workflow: adding, renaming, recolouring, ordering and removing them. */
@ApplicationScoped
class StageService(
    private val db: Db,
    private val workflows: WorkflowService,
) {
    @Transactional
    fun addStage(
        id: UUID,
        request: CreateStageRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        val workflow = workflows.load(id, caller, manage = true)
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
        return workflows.publish(workflow, StageEntity.ofWorkflow(id), ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun updateStage(
        id: UUID,
        stageId: UUID,
        request: UpdateStageRequest,
        caller: Caller,
    ): WorkflowDto {
        request.validate().throwIfAny()
        val workflow = workflows.load(id, caller, manage = true)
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
                    TaskEntity.list("stageId", stageId).onEach { WorkflowService.applyCompletion(it, category, caller.userId) }
                }.orEmpty()
        workflows.requireValidStages(stages)
        stage.updatedAt = Instant.now()
        db.flush()
        changedTasks.forEach { workflows.publishTask(it, caller) }
        return workflows.publish(workflow, stages, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun moveStage(
        id: UUID,
        stageId: UUID,
        placement: Placement,
        caller: Caller,
    ): WorkflowDto {
        val workflow = workflows.load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        val stage = stages.firstOrNull { it.id == stageId } ?: throw NotFoundProblem("stage.not_found")
        val (position, _) = place(stages - stage, placement, { it.id }, { it.position }, { s, p -> s.position = p })
        stage.position = position
        db.flush()
        return workflows.publish(workflow, StageEntity.ofWorkflow(id), ChangeOperation.UPDATED, caller)
    }

    /** Deletes a stage. Tasks in it move to [moveTasksTo] (required when there are any). */
    @Transactional
    fun deleteStage(
        id: UUID,
        stageId: UUID,
        moveTasksTo: UUID?,
        caller: Caller,
    ): WorkflowDto {
        val workflow = workflows.load(id, caller, manage = true)
        val stages = StageEntity.ofWorkflow(id)
        val stage = stages.firstOrNull { it.id == stageId } ?: throw NotFoundProblem("stage.not_found")
        val tasks = TaskEntity.list("stageId", stageId)
        if (tasks.isNotEmpty()) {
            val target =
                stages.firstOrNull { it.id == moveTasksTo && it.id != stageId && it.archivedAt == null }
                    ?: throw ValidationProblem(listOf(ValidationError("moveTasksTo", ValidationError.REQUIRED)))
            tasks.forEach {
                it.stageId = target.id
                WorkflowService.applyCompletion(it, target.category, caller.userId)
            }
        }
        workflows.requireValidStages(stages - stage)
        db.flush()
        stage.delete()
        db.flush()
        tasks.forEach { workflows.publishTask(it, caller) }
        return workflows.publish(workflow, stages - stage, ChangeOperation.UPDATED, caller)
    }

    private fun requireUniqueStageName(
        stages: List<StageEntity>,
        name: String,
    ) {
        if (stages.any { it.archivedAt == null && it.name.equals(name.trim(), ignoreCase = true) }) {
            throw ConflictProblem("stage.name_taken", "This workflow already has a stage with this name")
        }
    }
}
