package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.feedback.AccentDot
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.conversation_open
import nl.komenzie.pms.app.resources.conversation_unread
import nl.komenzie.pms.app.resources.task_comments_empty
import nl.komenzie.pms.app.richtext.AsciiDoc
import nl.komenzie.pms.app.richtext.plainText
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.hasUnread
import org.jetbrains.compose.resources.stringResource

/**
 * Sticks to the bottom of a task when its conversation isn't beside it: the start of the newest
 * comment or change and when it was, and the button that opens the conversation. A dot marks
 * comments the reader hasn't seen yet.
 */
@Composable
internal fun ConversationFooter(
    model: TaskModel,
    onOpen: () -> Unit,
) {
    val comments by model.comments.items.state
        .collectAsState()
    val activity by model.activity.state.collectAsState()
    val read by model.comments.read.state
        .collectAsState()
    val all = comments.valueOrNull.orEmpty()
    val latest = remember(all, activity.valueOrNull) { newest(all, activity.valueOrNull.orEmpty()) }
    val unread = read.valueOrNull?.let { hasUnread(all, it.readUpTo, model.graph.me.user.id) } == true
    val unreadText = stringResource(Res.string.conversation_unread)
    val colors = PmsTheme.colors

    Column(Modifier.fillMaxWidth().background(colors.elevated1)) {
        HorizontalDivider()
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.conversation_open), onClick = onOpen)
                .semantics { if (unread) stateDescription = unreadText }
                .heightIn(min = 56.dp)
                .padding(start = Space.L, end = Space.XS, top = Space.S, bottom = Space.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    preview(latest, model),
                    style = PmsTheme.type.bodySmall,
                    color = if (unread) colors.contentEmphasis else colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (latest != null) {
                    Text(formatRelative(latest.at), style = PmsTheme.type.caption, color = colors.contentSubtle, maxLines = 1)
                }
            }
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(PmsIcons.Comment, null)
                if (unread) AccentDot(Modifier.align(Alignment.TopEnd).offset(x = (-8).dp, y = 8.dp))
            }
        }
    }
}

@Composable
private fun preview(
    latest: Newest?,
    model: TaskModel,
): String =
    when (latest) {
        null -> {
            stringResource(Res.string.task_comments_empty)
        }

        is Newest.Comment -> {
            // A comment with only a picture has no text: then just who wrote it.
            listOf(model.graph.users.name(latest.comment.authorId), AsciiDoc.plainText(latest.comment.body))
                .filter { it.isNotEmpty() }
                .joinToString(": ")
        }

        is Newest.Change -> {
            activityText(latest.change, model)
        }
    }
