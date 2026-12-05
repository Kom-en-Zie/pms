package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.TaskDto
import java.util.UUID

/** Sends a changed task to everyone watching its space, and returns it as the client sees it. */
@ApplicationScoped
class TaskPublisher(
    private val mapper: TaskMapper,
    private val changes: ChangePublisher,
) {
    fun publish(
        task: TaskEntity,
        spaceId: UUID,
        operation: ChangeOperation,
        caller: Caller,
    ): TaskDto {
        val dto = mapper.toDto(task)
        changes.publish(EntityType.TASK, task.id, operation, spaceId, caller.userId, PmsJson.encodeToJsonElement(TaskDto.serializer(), dto))
        return dto
    }
}
