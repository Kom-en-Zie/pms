package nl.komenzie.pms.comment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.comment.CommentsReadDto
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskUserId
import java.time.Instant
import java.util.UUID

/**
 * Up to when people have read a task's comments, for the unread dot. Private to each person, so
 * nothing is published as a live change.
 */
@ApplicationScoped
class CommentReadService(
    private val guards: Guards,
    private val db: Db,
) {
    @Transactional
    fun get(
        taskId: UUID,
        caller: Caller,
    ): CommentsReadDto {
        guards.task(taskId, caller, PermissionLevel.VIEW)
        return CommentsReadDto(CommentReadEntity.findById(TaskUserId(taskId, caller.userId))?.readUpTo?.toShared())
    }

    /** Moves the marker forward to [CommentsReadDto.readUpTo] (now when absent), never back and never past now. */
    @Transactional
    fun markRead(
        taskId: UUID,
        request: CommentsReadDto,
        caller: Caller,
    ): CommentsReadDto {
        guards.task(taskId, caller, PermissionLevel.VIEW)
        val now = Instant.now()
        val upTo = minOf(request.readUpTo?.toJava() ?: now, now)
        // One statement, so two devices marking at the same moment can't collide.
        db.em
            .createNativeQuery(
                "insert into task_comment_read (task_id, user_id, read_up_to) values (?1, ?2, ?3) " +
                    "on conflict (task_id, user_id) do update set read_up_to = greatest(task_comment_read.read_up_to, excluded.read_up_to)",
            ).setParameter(1, taskId)
            .setParameter(2, caller.userId)
            .setParameter(3, upTo)
            .executeUpdate()
        return get(taskId, caller)
    }
}
