package nl.komenzie.pms.app.notifications

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.SidePanel
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.resources.notifications_empty
import nl.komenzie.pms.app.resources.notifications_mark_all
import nl.komenzie.pms.app.shell.rememberModel
import org.jetbrains.compose.resources.stringResource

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
