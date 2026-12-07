package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.notification.NotificationService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.util.UUID

/** Moving a task to another stage of its workflow, telling its watchers. */
@ApplicationScoped
class TaskStageService(
    private val guards: Guards,
    private val mapper: TaskMapper,
    private val activity: ActivityService,
    private val notifications: NotificationService,
    private val publisher: TaskPublisher,
    private val db: Db,
) {
    @Transactional
    fun changeStage(
        id: UUID,
        stageId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        if (!apply(task, list, stageId, caller)) return mapper.toDto(task)
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    /**
     * Puts [task] in a stage of [list]'s workflow, with its history and the watchers' notifications,
     * but doesn't publish it: the caller does, once it is done with the task. False when the task
     * already was in that stage. The caller has checked access.
     */
    fun apply(
        task: TaskEntity,
        list: TaskListEntity,
        stageId: UUID,
        caller: Caller,
    ): Boolean {
        val id = task.id
        val stage =
            StageEntity.findById(stageId)?.takeIf { it.workflowId == list.workflowId && it.archivedAt == null }
                ?: throw ValidationProblem(listOf(ValidationError("stageId", "not_in_workflow")))
        if (stage.id == task.stageId) return false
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
        return true
    }
}
