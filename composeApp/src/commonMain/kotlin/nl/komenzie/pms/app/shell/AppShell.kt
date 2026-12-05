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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.account.AccountScreen
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.AccentIndicator
import nl.komenzie.pms.app.designsystem.Brand
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.accentOnBlack
import nl.komenzie.pms.app.lists.TaskListScreen
import nl.komenzie.pms.app.manage.ManageSpaceScreen
import nl.komenzie.pms.app.mytasks.MyTasksScreen
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.notifications.NotificationsScreen
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.resources.nav_my_tasks
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.resources.nav_work
import nl.komenzie.pms.app.resources.task_select_hint
import nl.komenzie.pms.app.spaces.SpaceScreen
import nl.komenzie.pms.app.spaces.SpacesScreen
import nl.komenzie.pms.app.tasks.TaskScreen
import org.jetbrains.compose.resources.stringResource

/** Wide enough to show a list and a task side by side. */
@Composable
fun isExpanded(): Boolean =
    currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)

/**
 * The frame around every screen: bottom bar on phones, rail on wider screens, snackbars, and
 * quick transitions between screens.
 */
@Composable
fun AppShell(onLogout: () -> Unit) {
    val graph = LocalGraph.current
    val nav = graph.navigator
    val unread by graph.unread.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        graph.messages.flow.collect { message ->
            // A new message replaces the current one instead of queueing behind it.
            snackbar.currentSnackbarData?.dismiss()
            launch {
                val result =
                    snackbar.showSnackbar(
                        message.text,
                        actionLabel = message.actionLabel,
                        withDismissAction = message.actionLabel == null,
                        duration = if (message.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                if (result == SnackbarResult.ActionPerformed) message.action?.invoke()
            }
        }
    }

    // Material's indicator is hidden; AccentIndicator draws the accent pill instead (black with a
    // gradient icon in the light theme, the gradient with a black icon in the dark theme).
    val selectedIcon = if (accentOnBlack()) Color.White else Brand.OnGradient
    val itemColors =
        NavigationSuiteDefaults.itemColors(
            navigationBarItemColors =
                NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = selectedIcon,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
            navigationRailItemColors =
                NavigationRailItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = selectedIcon,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                ),
        )
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Tab.entries.forEach { tab ->
                item(
                    selected = nav.tab == tab,
                    onClick = { nav.select(tab) },
                    colors = itemColors,
                    icon = {
                        val icon =
                            when (tab) {
                                Tab.WORK -> PmsIcons.Work
                                Tab.MY_TASKS -> PmsIcons.Tasks
                                Tab.NOTIFICATIONS -> PmsIcons.Bell
                                Tab.ACCOUNT -> PmsIcons.Account
                            }
                        val indicated = @Composable { AccentIndicator(nav.tab == tab) { Icon(icon, null) } }
                        if (tab == Tab.NOTIFICATIONS && unread > 0) {
                            BadgedBox(badge = { Badge { Text(if (unread > 99) "99+" else unread.toString()) } }) { indicated() }
                        } else {
                            indicated()
                        }
                    },
                    label = {
                        Text(
                            stringResource(
                                when (tab) {
                                    Tab.WORK -> Res.string.nav_work
                                    Tab.MY_TASKS -> Res.string.nav_my_tasks
                                    Tab.NOTIFICATIONS -> Res.string.nav_notifications
                                    Tab.ACCOUNT -> Res.string.nav_account
                                },
                            ),
                        )
                    },
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            Screens(onLogout)
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
    }
}

/** What is on screen: one route, or on wide screens a list with its selected task beside it. */
private data class Frame(
    val tab: Tab,
    val main: Route,
    val detail: Route.Task? = null,
)

@Composable
private fun Screens(onLogout: () -> Unit) {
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
        transitionSpec = { screenTransition(nav.forward) },
        modifier = Modifier.fillMaxSize(),
    ) { target ->
        val main = target.main
        if (expanded && main is Route.TaskList) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) { TaskListScreen(main.id, selectedTask = target.detail?.id) }
                VerticalDivider()
                Surface(Modifier.width(520.dp).fillMaxHeight(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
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
        Route.Spaces -> SpacesScreen()
        is Route.Space -> SpaceScreen(route.id)
        is Route.ManageSpace -> ManageSpaceScreen(route.id)
        is Route.TaskList -> TaskListScreen(route.id, selectedTask = null)
        is Route.Task -> TaskScreen(route.id, inPane = false)
        Route.MyTasks -> MyTasksScreen()
        Route.Notifications -> NotificationsScreen()
        Route.Account -> AccountScreen(onLogout)
    }
}

/** A short slide plus fade; content is interactive immediately. */
private fun screenTransition(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1
    return (slideInHorizontally(Motion.normal()) { width -> direction * width / 10 } + fadeIn(Motion.normal())) togetherWith
        fadeOut(Motion.fast())
}

/**
 * State for one screen, with its own coroutine scope that is cancelled when the screen leaves the
 * composition (so live-update listeners don't pile up).
 */
@Composable
fun <T> rememberModel(
    vararg keys: Any?,
    create: (CoroutineScope) -> T,
): T {
    val scope = remember(*keys) { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    DisposableEffect(scope) { onDispose { scope.cancel() } }
    return remember(scope) { create(scope) }
}
