package nl.komenzie.pms.comment

import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.comment.CommentDto

fun CommentEntity.toDto() =
    CommentDto(
        id = id.toShared(),
        taskId = taskId.toShared(),
        parentCommentId = parentCommentId?.toShared(),
        authorId = authorId?.toShared(),
        body = body,
        createdAt = createdAt.toShared(),
        editedAt = editedAt?.toShared(),
        deletedAt = deletedAt?.toShared(),
        version = version,
    )
