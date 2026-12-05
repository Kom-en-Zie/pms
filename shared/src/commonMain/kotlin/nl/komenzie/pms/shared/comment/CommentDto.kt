package nl.komenzie.pms.shared.comment

import kotlinx.serialization.Serializable
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class CommentDto(
    val id: Uuid,
    val taskId: Uuid,
    val parentCommentId: Uuid? = null,
    val authorId: Uuid? = null,
    /** AsciiDoc; may reference attachments (`attachment:<id>`). Empty when deleted. */
    val body: String,
    val createdAt: Instant,
    val editedAt: Instant? = null,
    val deletedAt: Instant? = null,
    val version: Long = 0,
)
