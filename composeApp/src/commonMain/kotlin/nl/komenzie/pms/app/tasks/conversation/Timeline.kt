package nl.komenzie.pms.app.tasks.conversation

import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.comment.CommentDto
import kotlin.time.Instant

/** A row of a task's conversation. */
internal sealed interface TimelineEntry {
    val key: String

    /** A comment with its replies. */
    data class Thread(
        val comment: CommentDto,
        val replies: List<CommentDto>,
    ) : TimelineEntry {
        override val key get() = "comment-${comment.id}"
    }

    /** The changes to the task between two comments, oldest first. */
    data class History(
        val changes: List<ActivityDto>,
    ) : TimelineEntry {
        override val key get() = "history-${changes.first().id}"
    }
}

/** Comment threads in the order they were started, with the history between them grouped; oldest first. */
internal fun timeline(
    comments: List<CommentDto>,
    activity: List<ActivityDto>,
): List<TimelineEntry> {
    val ids = comments.mapTo(HashSet()) { it.id }
    // A reply whose comment is gone starts a thread of its own.
    val (replies, starts) = comments.partition { it.parentCommentId != null && it.parentCommentId in ids }
    val repliesTo = replies.sortedBy { it.createdAt }.groupBy { it.parentCommentId }
    val threads = starts.map { TimelineEntry.Thread(it, repliesTo[it.id].orEmpty()) }
    val events: List<Pair<Instant, Any>> =
        (threads.map { it.comment.createdAt to it } + activity.map { it.occurredAt to it }).sortedBy { it.first }

    val entries = ArrayList<TimelineEntry>()
    val changes = ArrayList<ActivityDto>()

    fun closeHistory() {
        if (changes.isNotEmpty()) entries += TimelineEntry.History(changes.toList())
        changes.clear()
    }
    for ((_, event) in events) {
        when (event) {
            is TimelineEntry.Thread -> {
                closeHistory()
                entries += event
            }

            is ActivityDto -> {
                changes += event
            }
        }
    }
    closeHistory()
    return entries
}

/** The newest thing in a conversation, for its preview. */
internal sealed interface Newest {
    val at: Instant

    data class Comment(
        val comment: CommentDto,
    ) : Newest {
        override val at get() = comment.createdAt
    }

    data class Change(
        val change: ActivityDto,
    ) : Newest {
        override val at get() = change.occurredAt
    }
}

/** The newest comment (replies included, deleted ones not) or change, whichever came last. */
internal fun newest(
    comments: List<CommentDto>,
    activity: List<ActivityDto>,
): Newest? {
    val comment = comments.filter { it.deletedAt == null }.maxByOrNull { it.createdAt }?.let(Newest::Comment)
    val change = activity.maxByOrNull { it.occurredAt }?.let(Newest::Change)
    return listOfNotNull(comment, change).maxByOrNull { it.at }
}
