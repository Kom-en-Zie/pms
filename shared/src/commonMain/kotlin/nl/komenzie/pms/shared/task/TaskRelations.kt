package nl.komenzie.pms.shared.task

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
enum class TaskRelationType {
    /** `from` must be finished before `to` can start. */
    BLOCKS,
    RELATES_TO,
    DUPLICATES,
}

@Serializable
data class TaskRelationDto(
    val id: Uuid,
    val fromTaskId: Uuid,
    val toTaskId: Uuid,
    val type: TaskRelationType,
)

/** POST /tasks/{id}/relations. */
@Serializable
data class CreateRelationRequest(
    val toTaskId: Uuid,
    val type: TaskRelationType,
)
