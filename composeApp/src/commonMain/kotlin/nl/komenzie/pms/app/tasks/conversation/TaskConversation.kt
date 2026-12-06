package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_comments_empty
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.comment.CommentDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/**
 * A task's conversation: comment threads with the history between them, newest at the bottom, and
 * the box to write a comment. Whatever it shows counts as read.
 */
@Composable
internal fun TaskConversation(
    model: TaskModel,
    permission: PermissionLevel?,
    modifier: Modifier = Modifier,
) {
    val comments by model.comments.items.state
        .collectAsState()
    val activity by model.activity.state.collectAsState()
    val read by model.comments.read.state
        .collectAsState()
    var replyTo by remember(model.id) { mutableStateOf<CommentDto?>(null) }

    Column(modifier) {
        LoadContent(comments, model.comments.items::refresh, Modifier.weight(1f).fillMaxWidth()) { all ->
            val entries = remember(all, activity.valueOrNull) { timeline(all, activity.valueOrNull.orEmpty()) }
            val listState = rememberLazyListState()
            // Whatever comes in while the conversation is open is read; also after the marker loads.
            LaunchedEffect(all.maxOfOrNull { it.createdAt }, read.valueOrNull?.readUpTo) { model.comments.markRead() }
            FollowNewest(listState, all, endIndex = entries.size + 1, me = model.graph.me.user.id)

            LazyColumn(
                Modifier.fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(Space.L),
                verticalArrangement = Arrangement.spacedBy(Space.M),
            ) {
                items(entries, key = { it.key }) { entry ->
                    Column(Modifier.widthIn(max = ReadableWidth)) {
                        when (entry) {
                            is TimelineEntry.Thread -> {
                                CommentThread(
                                    entry,
                                    canComment = permission?.includes(PermissionLevel.COMMENT) == true,
                                    isManager = permission == PermissionLevel.MANAGE,
                                    model = model,
                                    onReply = { replyTo = it },
                                )
                            }

                            is TimelineEntry.History -> {
                                HistoryGroup(entry.changes, model)
                            }
                        }
                    }
                }
                item(key = "empty") {
                    if (entries.none { it is TimelineEntry.Thread }) {
                        Text(
                            stringResource(Res.string.task_comments_empty),
                            style = PmsTheme.type.bodySmall,
                            color = PmsTheme.colors.contentSubtle,
                        )
                    }
                }
                item(key = "end") { Spacer(Modifier.height(1.dp)) }
            }
        }
        if (permission?.includes(PermissionLevel.COMMENT) == true) {
            HorizontalDivider()
            CommentComposer(model, replyTo, onClearReply = { replyTo = null }, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * Keeps the newest at the bottom in view, like a chat: when the conversation opens, when something
 * new comes in while the reader is at the bottom, and always after the reader's own comment. A reader
 * at the bottom also stays there when the list gets shorter, as when the keyboard opens.
 */
@Composable
private fun FollowNewest(
    listState: LazyListState,
    comments: List<CommentDto>,
    endIndex: Int,
    me: Uuid,
) {
    var following by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        // Only after a scroll ends: before the first scroll to the bottom, the top doesn't count.
        snapshotFlow { listState.isScrollInProgress }.drop(1).collect { scrolling ->
            if (!scrolling) following = !listState.canScrollForward
        }
    }
    val end by rememberUpdatedState(endIndex)
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.viewportSize.height }.drop(1).collect {
            if (following) listState.scrollToItem(end)
        }
    }
    val newest = comments.maxByOrNull { it.createdAt }
    var seen by remember { mutableStateOf(newest?.id) }
    LaunchedEffect(endIndex, comments.size) {
        val ownJustNow = newest != null && newest.id != seen && newest.authorId == me
        seen = newest?.id
        if (following || ownJustNow) listState.scrollToItem(endIndex)
    }
}
