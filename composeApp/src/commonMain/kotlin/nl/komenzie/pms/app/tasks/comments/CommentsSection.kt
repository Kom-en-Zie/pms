package nl.komenzie.pms.app.tasks.comments

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.feedback.LinearProgressIndicator
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_comment_hint
import nl.komenzie.pms.app.resources.task_comment_reply
import nl.komenzie.pms.app.resources.task_comment_send
import nl.komenzie.pms.app.resources.task_comments_empty
import nl.komenzie.pms.app.richtext.mention.MentionTextField
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.comment.CommentDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CommentsSection(
    canComment: Boolean,
    isManager: Boolean,
    model: TaskModel,
) {
    val comments by model.comments.items.state
        .collectAsState()
    val mentionable by model.comments.mentionable.state
        .collectAsState()
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var replyTo by remember { mutableStateOf<CommentDto?>(null) }
    val scope = rememberCoroutineScope()
    val all = comments.valueOrNull.orEmpty()
    val threads = all.filter { it.parentCommentId == null }
    val replies = all.filter { it.parentCommentId != null }.groupBy { it.parentCommentId }

    fun send() {
        if (draft.text.isBlank()) return
        model.comments.add(draft.text, replyTo?.id)
        draft = TextFieldValue("")
        replyTo = null
    }
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (all.isEmpty()) {
            Text(
                stringResource(Res.string.task_comments_empty),
                style = PmsTheme.type.body,
                color = PmsTheme.colors.contentSubtle,
            )
        }
        threads.forEach { comment ->
            CommentView(comment, canComment, isManager, model, onReply = { replyTo = comment })
            replies[comment.id].orEmpty().forEach { reply ->
                Box(Modifier.padding(start = 40.dp)) { CommentView(reply, canComment, isManager, model, onReply = { replyTo = comment }) }
            }
        }
        if (canComment) {
            AnimatedVisibility(
                replyTo != null,
                enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
                exit =
                    shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.task_comment_reply) + ": " + model.graph.users.name(replyTo?.authorId),
                        style = PmsTheme.type.bodySmall,
                        color = PmsTheme.colors.contentEmphasis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { replyTo = null }) { Icon(PmsIcons.Close, null) }
                }
            }
            MentionTextField(
                value = draft,
                onValueChange = { draft = it },
                mentionable = mentionable.valueOrNull.orEmpty(),
                placeholder = stringResource(Res.string.task_comment_hint),
                onSubmit = ::send,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    scope.launch {
                        model.files.uploadForText()?.let { snippet ->
                            val at = draft.selection.start
                            draft =
                                TextFieldValue(
                                    draft.text.substring(0, at) + snippet + draft.text.substring(at),
                                    TextRange(at + snippet.length),
                                )
                        }
                    }
                }) { Icon(PmsIcons.Attach, null) }
                if (model.files.uploading.intValue > 0) LinearProgressIndicator(Modifier.width(96.dp))
                Spacer(Modifier.weight(1f))
                Button(onClick = ::send, enabled = draft.text.isNotBlank()) {
                    Icon(PmsIcons.Send, null, Modifier.size(20.dp))
                    Text(stringResource(Res.string.task_comment_send))
                }
            }
        }
    }
}
