package nl.komenzie.pms.app.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.account.AccountScreen
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.VerticalDivider
import nl.komenzie.pms.app.designsystem.layout.isExpanded
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.lists.TaskListScreen
import nl.komenzie.pms.app.manage.ManageSpaceScreen
import nl.komenzie.pms.app.mytasks.MyTasksScreen
import nl.komenzie.pms.app.navigation.Direction
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_select_hint
import nl.komenzie.pms.app.spaces.ListsScreen
import nl.komenzie.pms.app.spaces.home.SpaceHomeScreen
import nl.komenzie.pms.app.tasks.TaskScreen
import nl.komenzie.pms.shared.list.TaskListKind
import org.jetbrains.compose.resources.stringResource

/** What is on screen: one route, or on wide screens a list with its selected task beside it. */
private data class Frame(
    val tab: Tab,
    val main: Route,
    val detail: Route.Task? = null,
)

@Composable
internal fun Screens(onLogout: () -> Unit) {
    val nav = LocalGraph.current.navigator
    val expanded = isExpanded()
    val stack = nav.stack
    val current = stack.last()
    val previous = stack.getOrNull(stack.size - 2)
    val frame =
        when {
            expanded && current is Route.Task && previous is Route.TaskList -> Frame(nav.tab, previous, current)
            else -> Frame(nav.tab, current)
        }

    AnimatedContent(
        targetState = frame,
        contentKey = { it.tab to it.main },
        transitionSpec = { screenTransition(nav.direction) },
        modifier = Modifier.fillMaxSize(),
    ) { target ->
        val main = target.main
        if (expanded && main is Route.TaskList) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) { TaskListScreen(main.id, selectedTask = target.detail?.id) }
                VerticalDivider()
                Surface(Modifier.width(520.dp).fillMaxHeight(), color = PmsTheme.colors.backgroundSunken) {
                    AnimatedContent(
                        targetState = target.detail,
                        transitionSpec = { fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast()) },
                    ) { detail ->
                        if (detail == null) {
                            Box(
                                Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) { EmptyState(stringResource(Res.string.task_select_hint)) }
                        } else {
                            TaskScreen(detail.id, inPane = true)
                        }
                    }
                }
            }
        } else {
            RouteScreen(main, onLogout)
        }
    }
}

@Composable
private fun RouteScreen(
    route: Route,
    onLogout: () -> Unit,
) {
    when (route) {
        is Route.Home -> SpaceHomeScreen(route.space)
        is Route.Sections -> ListsScreen(route.space, TaskListKind.SECTION)
        is Route.Projects -> ListsScreen(route.space, TaskListKind.PROJECT)
        is Route.MyWork -> MyTasksScreen(route.space)
        is Route.ManageSpace -> ManageSpaceScreen(route.id)
        is Route.TaskList -> TaskListScreen(route.id, selectedTask = null)
        is Route.Task -> TaskScreen(route.id, inPane = false)
        Route.Account -> AccountScreen(onLogout)
    }
}

/** A short slide plus fade, in the direction of the move (only a fade for another space); content is interactive immediately. */
private fun screenTransition(direction: Direction): ContentTransform {
    val sign =
        when (direction) {
            Direction.FORWARD -> 1
            Direction.BACK -> -1
            Direction.NONE -> return fadeIn(Motion.normal()) togetherWith fadeOut(Motion.fast())
        }
    return (slideInHorizontally(Motion.normal()) { width -> sign * width / 10 } + fadeIn(Motion.normal())) togetherWith
        fadeOut(Motion.fast())
}
