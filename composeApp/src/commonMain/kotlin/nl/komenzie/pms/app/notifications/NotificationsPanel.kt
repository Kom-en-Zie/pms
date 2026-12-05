package nl.komenzie.pms.app.notifications

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.designsystem.AccentDot
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.Brand
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.HorizontalDivider
import nl.komenzie.pms.app.designsystem.Icon
import nl.komenzie.pms.app.designsystem.IconButton
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.SidePanel
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.formatRelative
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.resources.notif_comment_added
import nl.komenzie.pms.app.resources.notif_comment_mentioned
import nl.komenzie.pms.app.resources.notif_other
import nl.komenzie.pms.app.resources.notif_task_assigned
import nl.komenzie.pms.app.resources.notif_task_stage_changed
import nl.komenzie.pms.app.resources.notifications_empty
import nl.komenzie.pms.app.resources.notifications_mark_all
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.notification.NotificationTypes
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private class NotificationsModel(
    val graph: AppGraph,
    scope: CoroutineScope,
) {
    val notifications =
        Resource(graph, scope, "notifications") {
            graph.api.get<List<NotificationDto>>(ApiPaths.MY_NOTIFICATIONS + "?limit=100")
        }

    init {
        scope.launch { graph.changes(EntityType.NOTIFICATION).collect { notifications.refresh() } }
    }

    fun open(notification: NotificationDto) {
        if (notification.readAt == null) {
            notifications.update { all -> all.map { if (it.id == notification.id) it.copy(readAt = Clock.System.now()) else it } }
            graph.launchAttempt {
                graph.api.call("POST", ApiPaths.myNotificationRead(notification.id))
                graph.refreshUnread()
            }
        }
        notification.taskId?.let { graph.navigator.push(Route.Task(it)) }
    }

    fun markAllRead() {
        val now = Clock.System.now()
        notifications.update { all -> all.map { it.copy(readAt = it.readAt ?: now) } }
        graph.launchAttempt {
            graph.api.call("POST", ApiPaths.MY_NOTIFICATIONS_READ_ALL)
            graph.refreshUnread()
        }
    }
}

/**
 * The notifications as a flyout beside the screen (or over it on narrow windows). Opening one
 * shows its task in the main area, like a task beside its list; [onOpened] lets the shell close
 * the flyout when it covers that task.
 */
@Composable
fun NotificationsPanel(
    onClose: () -> Unit,
    onOpened: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val graph = LocalGraph.current
    val model = rememberModel { NotificationsModel(graph, it) }
    val load by model.notifications.state.collectAsState()
    val openTask = (graph.navigator.current as? Route.Task)?.id
    SidePanel(
        title = stringResource(Res.string.nav_notifications),
        onClose = onClose,
        modifier = modifier,
        actions = {
            IconButton(onClick = model::markAllRead) { Icon(PmsIcons.DoneAll, stringResource(Res.string.notifications_mark_all)) }
        },
    ) {
        LoadContent(load, model.notifications::refresh) { all ->
            if (all.isEmpty()) {
                EmptyState(stringResource(Res.string.notifications_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(all, key = { it.id.toString() }) { notification ->
                        NotificationRow(
                            notification,
                            selected = notification.taskId != null && notification.taskId == openTask,
                            model = model,
                            onClick = {
                                model.open(notification)
                                onOpened()
                            },
                            modifier = Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notification: NotificationDto,
    selected: Boolean,
    model: NotificationsModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unread = notification.readAt == null
    val colors = PmsTheme.colors
    // Unread: a quiet grey row with the accent dot. The one whose task is open gets a bar, like a selected row.
    val background by animateColorAsState(
        when {
            selected -> colors.selected
            unread -> colors.emphasisSecondary
            else -> Color.Transparent
        },
        Motion.normal(),
    )
    val bar = if (colors.isDark) Brand.gradient else SolidColor(colors.contentEmphasis)
    val actor = model.graph.users.name(notification.actorId)

    fun data(key: String) = (notification.data[key] as? JsonPrimitive)?.contentOrNull ?: ""
    val text =
        when (notification.type) {
            NotificationTypes.TASK_ASSIGNED -> {
                stringResource(Res.string.notif_task_assigned, actor, data("title"))
            }

            NotificationTypes.TASK_STAGE_CHANGED -> {
                stringResource(
                    Res.string.notif_task_stage_changed,
                    actor,
                    data("title"),
                    data("stageName"),
                )
            }

            NotificationTypes.COMMENT_ADDED -> {
                stringResource(Res.string.notif_comment_added, actor, data("title"))
            }

            NotificationTypes.COMMENT_MENTIONED -> {
                stringResource(Res.string.notif_comment_mentioned, actor, data("title"))
            }

            else -> {
                stringResource(Res.string.notif_other, actor, notification.type)
            }
        }
    Column(
        modifier
            .background(background)
            .drawBehind { if (selected) drawRect(bar, size = Size(4.dp.toPx(), size.height)) },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(actor, 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(text, style = PmsTheme.type.bodySmall)
                Text(
                    formatRelative(notification.createdAt),
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
            if (unread) AccentDot()
        }
        HorizontalDivider(color = PmsTheme.colors.borderSubtle)
    }
}
