package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.notification.NotificationService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.space.Guards
import java.util.UUID

/** Who is assigned to a task and who watches it. */
@ApplicationScoped
class TaskPeopleService(
    private val guards: Guards,
    private val activity: ActivityService,
    private val notifications: NotificationService,
    private val publisher: TaskPublisher,
    private val db: Db,
) {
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
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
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
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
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
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    internal fun notifyAssigned(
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
