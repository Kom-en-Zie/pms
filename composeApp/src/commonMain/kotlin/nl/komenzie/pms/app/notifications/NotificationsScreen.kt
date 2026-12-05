package nl.komenzie.pms.app.notifications

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsIcons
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

@Composable
fun NotificationsScreen() {
    val graph = LocalGraph.current
    val model = rememberModel { NotificationsModel(graph, it) }
    val load by model.notifications.state.collectAsState()
    Scaffold(
        topBar = {
            PmsCenteredTopBar(stringResource(Res.string.nav_notifications)) {
                IconButton(onClick = model::markAllRead) { Icon(PmsIcons.DoneAll, stringResource(Res.string.notifications_mark_all)) }
            }
        },
    ) { padding ->
        LoadContent(load, model.notifications::refresh, Modifier.padding(padding)) { all ->
            if (all.isEmpty()) {
                EmptyState(stringResource(Res.string.notifications_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                    items(all, key = { it.id.toString() }) { notification ->
                        NotificationRow(notification, model, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    notification: NotificationDto,
    model: NotificationsModel,
    modifier: Modifier = Modifier,
) {
    val unread = notification.readAt == null
    val background by animateColorAsState(
        if (unread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent,
        Motion.normal(),
    )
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
    Column(modifier.background(background)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    model.open(
                        notification,
                    )
                }.heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(actor, 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(text, style = MaterialTheme.typography.bodyMedium)
                Text(
                    formatRelative(notification.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (unread) Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}
