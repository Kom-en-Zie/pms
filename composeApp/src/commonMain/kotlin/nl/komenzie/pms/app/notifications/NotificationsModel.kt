package nl.komenzie.pms.app.notifications

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationDto
import kotlin.time.Clock

internal class NotificationsModel(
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
