package nl.komenzie.pms.shared.comment

import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * GET and PUT /tasks/{id}/comments/read: up to when the caller has read a task's comments. Other
 * people's comments created after it are unread. Requires VIEW.
 */
@Serializable
data class CommentsReadDto(
    /** Null when never read. In a PUT: the newest comment seen; the marker never moves back or past now. */
    val readUpTo: Instant? = null,
)
