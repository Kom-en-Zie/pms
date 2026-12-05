package nl.komenzie.pms.shared.comment

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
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

/** POST /tasks/{id}/comments. Requires COMMENT. */
@Serializable
data class CreateCommentRequest(
    /** AsciiDoc. */
    val body: String,
    val parentCommentId: Uuid? = null,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("body", body, Validators.DESCRIPTION_MAX_LENGTH)
}

/** PATCH /comments/{id}. Only the author. */
@Serializable
data class UpdateCommentRequest(
    val body: String,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("body", body, Validators.DESCRIPTION_MAX_LENGTH)
}
