package nl.komenzie.pms.app.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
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
import nl.komenzie.pms.app.people.PersonDialog
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_select_hint
import nl.komenzie.pms.app.spaces.ListsScreen
import nl.komenzie.pms.app.spaces.home.SpaceHomeScreen
import nl.komenzie.pms.app.tasks.ConversationBesideMinWidth
import nl.komenzie.pms.app.tasks.TaskScreen
import nl.komenzie.pms.app.tasks.conversation.TaskConversationScreen
import nl.komenzie.pms.app.tasks.conversation.conversationTransition
import nl.komenzie.pms.shared.list.TaskListKind
import org.jetbrains.compose.resources.stringResource

/** Room the list keeps beside an open task. */
private val MinListWidth = 360.dp

/** The pane for a task, and for each half when its conversation is beside it. */
private val PaneWidth = 520.dp

/** What is on screen: one route, or on wide screens a list with its selected task beside it. */
private data class Frame(
    val tab: Tab,
    val main: Route,
    val detail: Route.Task? = null,
)

/**
 * A task on top of its list shows beside it on wide screens, also when its conversation was
 * opened on top of it on a narrow screen (the conversation is part of the pane there).
 */
private fun frameOf(
    tab: Tab,
    stack: List<Route>,
    expanded: Boolean,
): Frame {
    val current = stack.last()
    if (expanded) {
        val taskAt =
            when (current) {
                is Route.Task -> stack.lastIndex
                is Route.TaskComments -> (stack.lastIndex - 1).takeIf { stack.getOrNull(it) == Route.Task(current.id) }
                else -> null
            }
        val list = taskAt?.let { stack.getOrNull(it - 1) as? Route.TaskList }
        if (list != null) return Frame(tab, list, stack[taskAt] as Route.Task)
    }
    return Frame(tab, current)
}

@Composable
internal fun Screens(onLogout: () -> Unit) {
    val nav = LocalGraph.current.navigator
    val expanded = isExpanded()
    val current = nav.current
    // A profile opens as a modal over the screen below it, which stays as it is.
    val person = current as? Route.Person
    val below = nav.stack.dropLastWhile { it is Route.Person }.ifEmpty { listOf(nav.tab.root(nav.space)) }
    val frame = frameOf(nav.tab, below, expanded)
    if (current is Route.TaskComments && frame.detail != null) {
        // Widened with the conversation open on top: the pane shows it now, so drop its screen.
        LaunchedEffect(current) { nav.back() }
    }
    if (person != null) PersonDialog(person.id, onDismiss = nav::back)

    AnimatedContent(
        targetState = frame,
        contentKey = { it.tab to it.main },
        transitionSpec = { screenTransition(initialState.main, targetState.main, nav.direction) },
        modifier = Modifier.fillMaxSize(),
    ) { target ->
        val main = target.main
        if (expanded && main is Route.TaskList) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // With a task open, the pane doubles to show its conversation beside it, as far as the list leaves room.
                val doubled = minOf(PaneWidth * 2 + 1.dp, maxWidth - MinListWidth - 1.dp)
                val open by animateFloatAsState(if (target.detail != null) 1f else 0f, Motion.normal())
                val paneWidth = if (doubled >= ConversationBesideMinWidth) lerp(PaneWidth, doubled, open) else PaneWidth
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) { TaskListScreen(main.id, selectedTask = target.detail?.id) }
                    VerticalDivider()
                    Surface(Modifier.width(paneWidth).fillMaxHeight(), color = PmsTheme.colors.backgroundSunken) {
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

        is Route.TaskComments -> TaskConversationScreen(route.id)

        // Shown as a modal over the screen below; see Screens.
        is Route.Person -> Unit

        Route.Account -> AccountScreen(onLogout)
    }
}

/**
 * A short slide plus fade, in the direction of the move (only a fade for another space); content is
 * interactive immediately. A task's conversation slides in over the task, and out again.
 */
private fun screenTransition(
    from: Route,
    to: Route,
    direction: Direction,
): ContentTransform {
    if (to is Route.TaskComments && from == Route.Task(to.id)) return conversationTransition(opening = true)
    if (from is Route.TaskComments && to == Route.Task(from.id)) return conversationTransition(opening = false)
    val sign =
        when (direction) {
            Direction.FORWARD -> 1
            Direction.BACK -> -1
            Direction.NONE -> return fadeIn(Motion.normal()) togetherWith fadeOut(Motion.fast())
        }
    return (slideInHorizontally(Motion.normal()) { width -> sign * width / 10 } + fadeIn(Motion.normal())) togetherWith
        fadeOut(Motion.fast())
}
