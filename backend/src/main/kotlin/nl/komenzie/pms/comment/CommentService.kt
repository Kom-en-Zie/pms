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
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.CreateCommentRequest
import nl.komenzie.pms.shared.comment.Mentions
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskUserId
import nl.komenzie.pms.task.TaskWatcherEntity
import nl.komenzie.pms.user.AppUserEntity
import java.time.Instant
import java.util.UUID
import kotlin.uuid.Uuid

@ApplicationScoped
class CommentService(
    private val guards: Guards,
    private val access: AccessService,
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
        // Watchers hear about the comment; mentioned people get a mention instead (not both).
        val mentioned = notifyMentions(comment, task.title, list.spaceId, alreadyMentioned = emptySet(), caller)
        TaskWatcherEntity.list("id.taskId", taskId).map { it.id.userId!! }.filter { it !in mentioned }.forEach { watcher ->
            notifications.notify(
                watcher,
                NotificationTypes.COMMENT_ADDED,
                caller.userId,
                list.spaceId,
                taskId,
                commentData(task.title, comment),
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
        val before = Mentions.extract(comment.body)
        comment.body = request.body
        comment.editedAt = Instant.now()
        db.flush()
        indexer.reindex(comment.taskId)
        // Only people who weren't mentioned before hear about it.
        notifyMentions(comment, context.task.title, context.spaceId, alreadyMentioned = before, caller)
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

    /**
     * People who can be @-mentioned on a task: active users who can see it, optionally filtered by
     * name. Mentioning anyone else has no effect.
     */
    @Transactional
    fun mentionable(
        taskId: UUID,
        query: String?,
        caller: Caller,
    ): List<UserDto> {
        val context = guards.task(taskId, caller, PermissionLevel.VIEW)
        val ids = access.usersWhoCanView(context.spaceId)
        if (ids.isEmpty()) return emptyList()
        return AppUserEntity
            .list("id in ?1 order by lower(displayName)", ids)
            .filter { query.isNullOrBlank() || it.displayName.contains(query.trim(), ignoreCase = true) }
            .map { it.toDto() }
    }

    /**
     * Notifies people mentioned in the comment (except [alreadyMentioned] and the author) who can
     * see the task, and makes them watchers. Returns who was mentioned.
     */
    private fun notifyMentions(
        comment: CommentEntity,
        title: String,
        spaceId: UUID,
        alreadyMentioned: Set<Uuid>,
        caller: Caller,
    ): Set<UUID> {
        val mentioned = (Mentions.extract(comment.body) - alreadyMentioned).map { it.toJava() }.toSet() - caller.userId
        if (mentioned.isEmpty()) return emptySet()
        val reachable = mentioned.intersect(access.usersWhoCanView(spaceId))
        for (userId in reachable) {
            if (TaskWatcherEntity.findById(TaskUserId(comment.taskId, userId)) == null) {
                TaskWatcherEntity().also { it.id = TaskUserId(comment.taskId, userId) }.persist()
            }
            notifications.notify(
                userId,
                NotificationTypes.COMMENT_MENTIONED,
                caller.userId,
                spaceId,
                comment.taskId,
                commentData(title, comment),
            )
        }
        db.flush()
        return reachable
    }

    private fun commentData(
        title: String,
        comment: CommentEntity,
    ) = buildJsonObject {
        put("title", title)
        put("commentId", comment.id.toString())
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
