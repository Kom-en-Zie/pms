package nl.komenzie.pms.task

import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.toJsonText
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.user.AppUserEntity
import java.time.Instant
import java.util.UUID

// Small helpers on task rows, shared by the task services.

/** The task and all tasks below it. */
internal fun subtreeOf(task: TaskEntity): Set<UUID> {
    val children = TaskEntity.list("listId", task.listId).groupBy({ it.parentTaskId }, { it.id })
    val result = LinkedHashSet<UUID>()
    val queue = ArrayDeque(listOf(task.id))
    while (queue.isNotEmpty()) {
        val next = queue.removeFirst()
        if (result.add(next)) children[next]?.let(queue::addAll)
    }
    return result
}

internal fun siblingsOf(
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

internal fun requireActiveUsers(
    ids: List<UUID>,
    field: String,
) {
    if (ids.isNotEmpty() && AppUserEntity.count("id in ?1 and isActive = true", ids.toSet()) != ids.toSet().size.toLong()) {
        throw ValidationProblem(listOf(ValidationError(field, "unknown_user")))
    }
}

internal fun addAssigneeRow(
    taskId: UUID,
    userId: UUID,
) {
    if (TaskAssigneeEntity.findById(TaskUserId(taskId, userId)) == null) {
        TaskAssigneeEntity().also { it.id = TaskUserId(taskId, userId) }.persist()
    }
}

internal fun addWatcherRow(
    taskId: UUID,
    userId: UUID,
) {
    if (TaskWatcherEntity.findById(TaskUserId(taskId, userId)) == null) {
        TaskWatcherEntity().also { it.id = TaskUserId(taskId, userId) }.persist()
    }
}

internal fun putValue(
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
