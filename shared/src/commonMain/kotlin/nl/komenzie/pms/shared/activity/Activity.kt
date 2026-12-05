package nl.komenzie.pms.shared.activity

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** An entry in the history of a space, list or task ("Anna moved this task to Klaar"). */
@Serializable
data class ActivityDto(
    val id: Uuid,
    val occurredAt: Instant,
    val actorId: Uuid? = null,
    val spaceId: Uuid,
    val listId: Uuid? = null,
    val taskId: Uuid? = null,
    /** Open-ended, see [ActivityTypes]. Clients show unknown types generically. */
    val type: String,
    val data: JsonObject = JsonObject(emptyMap()),
)

/** Known activity types. The `data` keys are documented per type. */
object ActivityTypes {
    const val TASK_CREATED = "task.created"

    /** data: `from`, `to` (stage ids) */
    const val TASK_STAGE_CHANGED = "task.stage_changed"

    /** data: `from`, `to` (list ids) */
    const val TASK_MOVED = "task.moved"

    /** data: `userId` */
    const val TASK_ASSIGNEE_ADDED = "task.assignee_added"

    /** data: `userId` */
    const val TASK_ASSIGNEE_REMOVED = "task.assignee_removed"

    /** data: `propertyId`, `from`, `to` */
    const val TASK_PROPERTY_CHANGED = "task.property_changed"

    /** data: `from`, `to` (status) */
    const val LIST_STATUS_CHANGED = "list.status_changed"

    /** A file was deleted permanently. data: `attachmentId` (no file name: it may be what had to go) */
    const val ATTACHMENT_PURGED = "attachment.purged"
}
