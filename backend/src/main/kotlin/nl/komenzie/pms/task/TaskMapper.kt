package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationDto

/** Builds task DTOs, loading assignees, watchers, values and subtask counts in a few queries. */
@ApplicationScoped
class TaskMapper {
    fun toDtos(tasks: List<TaskEntity>): List<TaskDto> {
        if (tasks.isEmpty()) return emptyList()
        val ids = tasks.map { it.id }
        val assignees =
            TaskAssigneeEntity.list("id.taskId in ?1 order by assignedAt", ids).groupBy({
                it.id.taskId!!
            }, { it.id.userId!!.toShared() })
        val watchers =
            TaskWatcherEntity
                .list(
                    "id.taskId in ?1 order by createdAt",
                    ids,
                ).groupBy({ it.id.taskId!! }, { it.id.userId!!.toShared() })
        val values = TaskPropertyValueEntity.list("id.taskId in ?1", ids).groupBy { it.id.taskId!! }
        val subtasks = TaskEntity.list("parentTaskId in ?1 and archivedAt is null", ids).groupingBy { it.parentTaskId!! }.eachCount()
        return tasks.map { task ->
            TaskDto(
                id = task.id.toShared(),
                number = task.number ?: 0,
                listId = task.listId.toShared(),
                parentTaskId = task.parentTaskId?.toShared(),
                stageId = task.stageId.toShared(),
                title = task.title,
                description = task.description,
                priority = task.priority,
                startDate = task.startDate?.toShared(),
                startTime = task.startTime?.toShared(),
                dueDate = task.dueDate?.toShared(),
                dueTime = task.dueTime?.toShared(),
                position = task.position,
                assigneeIds = assignees[task.id].orEmpty(),
                watcherIds = watchers[task.id].orEmpty(),
                properties =
                    values[task.id]
                        .orEmpty()
                        .mapNotNull { row ->
                            runCatching {
                                row.id.propertyId!!.toShared() to
                                    PmsJson.decodeFromString(
                                        PropertyValue.serializer(),
                                        row.value,
                                    )
                            }.getOrNull()
                        }.toMap(),
                subtaskCount = subtasks[task.id] ?: 0,
                completedAt = task.completedAt?.toShared(),
                completedBy = task.completedBy?.toShared(),
                recurrenceRule = task.recurrenceRule,
                archivedAt = task.archivedAt?.toShared(),
                createdAt = task.createdAt.toShared(),
                createdBy = task.createdBy?.toShared(),
                updatedAt = task.updatedAt.toShared(),
                version = task.version,
            )
        }
    }

    fun toDto(task: TaskEntity): TaskDto = toDtos(listOf(task)).single()
}

fun TaskRelationEntity.toDto() =
    TaskRelationDto(id = id.toShared(), fromTaskId = fromTaskId.toShared(), toTaskId = toTaskId.toShared(), type = type)
