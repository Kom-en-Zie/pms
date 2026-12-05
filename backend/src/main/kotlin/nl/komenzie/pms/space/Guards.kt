package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import nl.komenzie.pms.comment.CommentEntity
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.task.TaskEntity
import java.util.UUID

/** A task together with the list it is in (most checks need both). */
data class TaskInList(
    val task: TaskEntity,
    val list: TaskListEntity,
) {
    val spaceId: UUID get() = list.spaceId
}

/**
 * Loads a record and checks the caller's level in its space in one call. Without VIEW, records
 * are reported as not found, so their existence doesn't leak.
 */
@ApplicationScoped
class Guards(
    private val access: AccessService,
) {
    fun requireAdmin(caller: Caller) {
        if (!caller.isAdmin) throw ForbiddenProblem("admin_required", "Only administrators can do this")
    }

    fun level(
        spaceId: UUID,
        caller: Caller,
    ): PermissionLevel? = access.levelIn(spaceId, caller.subject)

    fun space(
        id: UUID,
        caller: Caller,
        level: PermissionLevel,
    ): SpaceEntity {
        val space = SpaceEntity.findById(id) ?: throw NotFoundProblem("space.not_found")
        access.require(id, caller.subject, level)
        return space
    }

    fun list(
        id: UUID,
        caller: Caller,
        level: PermissionLevel,
    ): TaskListEntity {
        val list = TaskListEntity.findById(id) ?: throw NotFoundProblem("list.not_found")
        access.require(list.spaceId, caller.subject, level, "list.not_found")
        return list
    }

    fun task(
        id: UUID,
        caller: Caller,
        level: PermissionLevel,
    ): TaskInList {
        val task = TaskEntity.findById(id) ?: throw NotFoundProblem("task.not_found")
        val list = TaskListEntity.findById(task.listId)!!
        access.require(list.spaceId, caller.subject, level, "task.not_found")
        return TaskInList(task, list)
    }

    fun comment(
        id: UUID,
        caller: Caller,
        level: PermissionLevel,
    ): Pair<CommentEntity, TaskInList> {
        val comment = CommentEntity.findById(id) ?: throw NotFoundProblem("comment.not_found")
        return comment to task(comment.taskId, caller, level)
    }

    /**
     * Checks access to a workflow or property owned by [ownerSpaceId]: reading needs sight of the
     * owner space or a space below it, changing needs MANAGE on the owner space.
     */
    fun definition(
        ownerSpaceId: UUID,
        caller: Caller,
        manage: Boolean,
        notFoundCode: String,
    ) {
        if (manage) {
            access.require(ownerSpaceId, caller.subject, PermissionLevel.MANAGE, notFoundCode)
        } else if (!access.canSeeDefinitionsOf(ownerSpaceId, caller.subject)) {
            throw NotFoundProblem(notFoundCode)
        }
    }
}
