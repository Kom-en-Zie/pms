package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.MoveTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.workflow.StageMapping
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.util.UUID

/** Moving tasks (with their subtasks) to another list, parent, stage or place among their siblings. */
@ApplicationScoped
class TaskMoveService(
    private val guards: Guards,
    private val activity: ActivityService,
    private val publisher: TaskPublisher,
    private val stages: TaskStageService,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /**
     * Moves a task (with its subtasks) to another list, parent and/or stage, and places it among its
     * siblings (as on a board: another column and a place in it). When the new list uses another
     * workflow, the stages of the whole subtree are remapped by category.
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
        // Without a placement the task keeps its place, unless it gets other siblings.
        val placement = request.placement ?: Placement.End.takeIf { listChanged || newParentId != task.parentTaskId }
        val (position, renumbered) =
            if (placement == null) {
                task.position to emptyList()
            } else {
                place(siblingsOf(toList.id, newParentId, exclude = id), placement, { it.id }, { it.position }, { s, p -> s.position = p })
            }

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
            moved.filter { it.id != id }.forEach { publisher.publish(it, toList.spaceId, ChangeOperation.UPDATED, caller) }
            if (fromList.spaceId !=
                toList.spaceId
            ) {
                changes.publish(EntityType.TASK, id, ChangeOperation.UPDATED, fromList.spaceId, caller.userId)
            }
        }
        renumbered.forEach { publisher.publish(it, toList.spaceId, ChangeOperation.UPDATED, caller) }
        val moved = TaskEntity.findById(id)!!
        request.stageId?.let { stages.apply(moved, toList, it.toJava(), caller) }
        return publisher.publish(moved, toList.spaceId, ChangeOperation.UPDATED, caller)
    }
}
