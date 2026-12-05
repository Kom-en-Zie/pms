package nl.komenzie.pms.app.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.CommentsReadDto
import nl.komenzie.pms.shared.comment.CreateCommentRequest
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.user.UserDto
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** A task's comments, and who can be mentioned in them. */
class TaskComments(
    private val model: TaskModel,
    scope: CoroutineScope,
) {
    private val graph = model.graph
    private val api = model.api

    val items = Resource(graph, scope, "comments:${model.id}") { api.get<List<CommentDto>>(ApiPaths.taskComments(model.id)) }
    val mentionable = Resource(graph, scope, "mentionable:${model.id}") { api.get<List<UserDto>>(ApiPaths.taskMentionable(model.id)) }

    /** Up to when the caller has read the comments. */
    val read = Resource(graph, scope, "comments-read:${model.id}") { api.get<CommentsReadDto>(ApiPaths.taskCommentsRead(model.id)) }

    /** Marks every comment shown as read. Does nothing when they already are. */
    fun markRead() {
        val newest = items.value?.maxOfOrNull { it.createdAt } ?: return
        val upTo = read.value?.readUpTo
        if (upTo != null && upTo >= newest) return
        read.set(CommentsReadDto(newest))
        graph.launchAttempt {
            read.set(api.put<CommentsReadDto, CommentsReadDto>(ApiPaths.taskCommentsRead(model.id), CommentsReadDto(newest)))
        }
    }

    init {
        scope.launch { graph.changes(EntityType.COMMENT) { it.spaceId == model.spaceId }.collect { items.refresh() } }
    }

    fun add(
        body: String,
        replyTo: Uuid?,
    ) = graph.launchAttempt {
        val created = api.post<CreateCommentRequest, CommentDto>(ApiPaths.taskComments(model.id), CreateCommentRequest(body, replyTo))
        items.update { it + created }
        model.files.attachments.refresh()
    }

    fun edit(
        commentId: Uuid,
        body: String,
    ) = graph.launchAttempt {
        val updated = api.patch<UpdateCommentRequest, CommentDto>(ApiPaths.comment(commentId), UpdateCommentRequest(body))
        items.update { all -> all.map { if (it.id == commentId) updated else it } }
    }

    fun delete(commentId: Uuid) =
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.comment(commentId))
            items.refresh()
            model.files.attachments.refresh()
        }
}

/** Whether someone else wrote a comment after [readUpTo] (null: never read). Deleted ones don't count. */
fun hasUnread(
    comments: List<CommentDto>,
    readUpTo: Instant?,
    me: Uuid,
): Boolean = comments.any { it.authorId != me && it.deletedAt == null && (readUpTo == null || it.createdAt > readUpTo) }
