package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.comment.CommentDto

/** A comment with its replies indented below it. Replying to a reply continues the same thread. */
@Composable
internal fun CommentThread(
    thread: TimelineEntry.Thread,
    canComment: Boolean,
    isManager: Boolean,
    model: TaskModel,
    onReply: (CommentDto) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CommentView(thread.comment, canComment, isManager, model, onReply = { onReply(thread.comment) })
        thread.replies.forEach { reply ->
            Column(Modifier.padding(start = GutterWidth + 8.dp)) {
                CommentView(reply, canComment, isManager, model, onReply = { onReply(thread.comment) })
            }
        }
    }
}
