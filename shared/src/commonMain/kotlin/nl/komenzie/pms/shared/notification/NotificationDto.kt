package nl.komenzie.pms.shared.notification

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class NotificationDto(
    val id: Uuid,
    /** Open-ended, e.g. 'task.assigned', 'comment.mentioned'. */
    val type: String,
    val actorId: Uuid? = null,
    val spaceId: Uuid? = null,
    val taskId: Uuid? = null,
    val data: JsonObject = JsonObject(emptyMap()),
    val createdAt: Instant,
    val readAt: Instant? = null,
)
