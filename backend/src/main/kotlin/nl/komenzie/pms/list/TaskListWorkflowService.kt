package nl.komenzie.pms.list

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.list.ChangeWorkflowRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.workflow.StageMapping
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPublisher
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.util.UUID

/** Switching a list to another workflow, moving its tasks to matching stages. */
@ApplicationScoped
class TaskListWorkflowService(
    private val guards: Guards,
    private val taskPublisher: TaskPublisher,
    private val db: Db,
    private val lists: TaskListService,
) {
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
        lists.requireUsableWorkflow(workflowId, list.spaceId)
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
        moved.forEach { taskPublisher.publish(it, list.spaceId, ChangeOperation.UPDATED, caller) }
        return lists.publish(list, ChangeOperation.UPDATED, caller)
    }
}
