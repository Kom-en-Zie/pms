package nl.komenzie.pms.comment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.attachment.TaskAttachmentIndexer
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.notification.NotificationService
import nl.komenzie.pms.notification.NotificationTypes
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.CreateCommentRequest
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskUserId
import nl.komenzie.pms.task.TaskWatcherEntity
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class CommentService(
    private val guards: Guards,
    private val indexer: TaskAttachmentIndexer,
    private val notifications: NotificationService,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Oldest first; deleted comments stay (with an empty body) so replies keep their thread. */
    @Transactional
    fun ofTask(
        taskId: UUID,
        caller: Caller,
    ): List<CommentDto> {
        guards.task(taskId, caller, PermissionLevel.VIEW)
        return CommentEntity.ofTask(taskId).map { it.toDto() }
    }

    @Transactional
    fun create(
        taskId: UUID,
        request: CreateCommentRequest,
        caller: Caller,
    ): CommentDto {
        request.validate().throwIfAny()
        val (task, list) = guards.task(taskId, caller, PermissionLevel.COMMENT)
        // One level of threads: a reply to a reply belongs to the same thread.
        val parentId =
            request.parentCommentId?.toJava()?.let { id ->
                val parent =
                    CommentEntity.findById(id)?.takeIf { it.taskId == taskId }
                        ?: throw ValidationProblem(listOf(ValidationError("parentCommentId", "not_on_task")))
                parent.parentCommentId ?: parent.id
            }
        val comment =
            CommentEntity().also {
                it.taskId = taskId
                it.parentCommentId = parentId
                it.authorId = caller.userId
                it.body = request.body
            }
        comment.persist()
        if (TaskWatcherEntity.findById(TaskUserId(taskId, caller.userId)) == null) {
            TaskWatcherEntity().also { it.id = TaskUserId(taskId, caller.userId) }.persist()
        }
        db.flush()
        indexer.reindex(taskId)
        TaskWatcherEntity.list("id.taskId", taskId).map { it.id.userId!! }.forEach { watcher ->
            notifications.notify(
                watcher,
                NotificationTypes.COMMENT_ADDED,
                caller.userId,
                list.spaceId,
                taskId,
                buildJsonObject {
                    put("title", task.title)
                    put("commentId", comment.id.toString())
                },
            )
        }
        return publish(comment, list.spaceId, ChangeOperation.CREATED, caller)
    }

    /** Only the author can edit, and only while they may still comment. */
    @Transactional
    fun update(
        id: UUID,
        request: UpdateCommentRequest,
        caller: Caller,
    ): CommentDto {
        request.validate().throwIfAny()
        val (comment, context) = guards.comment(id, caller, PermissionLevel.COMMENT)
        if (comment.authorId != caller.userId) throw ForbiddenProblem("comment.not_author", "Only the author can edit a comment")
        if (comment.deletedAt != null) throw ConflictProblem("comment.deleted", "This comment was deleted")
        comment.body = request.body
        comment.editedAt = Instant.now()
        db.flush()
        indexer.reindex(comment.taskId)
        return publish(comment, context.spaceId, ChangeOperation.UPDATED, caller)
    }

    /** The author, or someone with MANAGE, can delete. The comment stays as "deleted" for its thread. */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val (comment, context) = guards.comment(id, caller, PermissionLevel.VIEW)
        val level = guards.level(context.spaceId, caller)
        val allowed =
            (comment.authorId == caller.userId && level?.includes(PermissionLevel.COMMENT) == true) ||
                level?.includes(PermissionLevel.MANAGE) == true
        if (!allowed) throw ForbiddenProblem("comment.not_author", "Only the author or a manager can delete a comment")
        if (comment.deletedAt != null) return
        comment.deletedAt = Instant.now()
        comment.body = ""
        db.flush()
        indexer.reindex(comment.taskId)
        publish(comment, context.spaceId, ChangeOperation.UPDATED, caller)
    }

    private fun publish(
        comment: CommentEntity,
        spaceId: UUID,
        operation: ChangeOperation,
        caller: Caller,
    ): CommentDto {
        val dto = comment.toDto()
        changes.publish(
            EntityType.COMMENT,
            comment.id,
            operation,
            spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(CommentDto.serializer(), dto),
        )
        return dto
    }
}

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
