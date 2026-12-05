package nl.komenzie.pms.app.shell

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.account.AccountScreen
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.Badge
import nl.komenzie.pms.app.designsystem.Brand
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.Icon
import nl.komenzie.pms.app.designsystem.LocalContentColor
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.Space
import nl.komenzie.pms.app.designsystem.Surface
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.ToastHost
import nl.komenzie.pms.app.designsystem.ToastHostState
import nl.komenzie.pms.app.designsystem.VerticalDivider
import nl.komenzie.pms.app.designsystem.elevation
import nl.komenzie.pms.app.designsystem.gradientContent
import nl.komenzie.pms.app.designsystem.isWide
import nl.komenzie.pms.app.lists.TaskListScreen
import nl.komenzie.pms.app.manage.ManageSpaceScreen
import nl.komenzie.pms.app.mytasks.MyTasksScreen
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.notifications.NotificationsPanel
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.app_name
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.resources.nav_my_tasks
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.resources.nav_work
import nl.komenzie.pms.app.resources.org_name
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
 * The frame around every screen, after Tractie's navigation bar: a black bar at the top on wider
 * windows, at the bottom (within thumb reach) on phones. Plus toasts and quick transitions.
 */
@Composable
fun AppShell(onLogout: () -> Unit) {
    val graph = LocalGraph.current
    val nav = graph.navigator
    val unread by graph.unread.collectAsState()
    val toasts = remember { ToastHostState() }

    LaunchedEffect(Unit) {
        graph.messages.flow.collect { message ->
            // A new message replaces the current one instead of queueing behind it.
            toasts.current?.dismiss()
            launch {
                if (toasts.show(message.text, message.actionLabel, long = message.actionLabel != null)) message.action?.invoke()
            }
        }
    }

    val wide = isWide()
    // Notifications are a flyout, not a page: docked beside the screen when there is room (like a
    // task beside its list), otherwise sliding in over it.
    var notificationsOpen by rememberSaveable { mutableStateOf(false) }
    val docked = isExpanded()
    val closeNotifications = { notificationsOpen = false }
    val selectTab = { tab: Tab ->
        if (!docked) notificationsOpen = false
        nav.select(tab)
    }
    Column(Modifier.fillMaxSize().background(PmsTheme.colors.background)) {
        if (wide) TopNavigation(nav.tab, unread, notificationsOpen, selectTab) { notificationsOpen = !notificationsOpen }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) { Screens(onLogout) }
                if (docked) {
                    AnimatedVisibility(
                        notificationsOpen,
                        enter = expandHorizontally(Motion.normal(), expandFrom = Alignment.Start) + fadeIn(Motion.normal()),
                        exit = shrinkHorizontally(Motion.fast(), shrinkTowards = Alignment.Start) + fadeOut(Motion.fast()),
                    ) {
                        Row(Modifier.fillMaxHeight()) {
                            VerticalDivider()
                            NotificationsPanel(closeNotifications, onOpened = {}, Modifier.width(400.dp).fillMaxHeight())
                        }
                    }
                }
            }
            if (!docked) {
                androidx.compose.animation.AnimatedVisibility(
                    notificationsOpen,
                    enter = fadeIn(Motion.normal()),
                    exit = fadeOut(Motion.fast()),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(PmsTheme.colors.overlay)
                            .clickable(interactionSource = null, indication = null, onClick = closeNotifications),
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    notificationsOpen,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                    enter = slideInHorizontally(Motion.normal()) { it } + fadeIn(Motion.normal()),
                    exit = slideOutHorizontally(Motion.fast()) { it } + fadeOut(Motion.fast()),
                ) {
                    NotificationsPanel(
                        closeNotifications,
                        onOpened = closeNotifications,
                        Modifier
                            .fillMaxHeight()
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .elevation(8.dp, RectangleShape),
                    )
                }
            }
            ToastHost(toasts, Modifier.align(Alignment.BottomCenter))
        }
        if (!wide) BottomNavigation(nav.tab, unread, notificationsOpen, selectTab) { notificationsOpen = !notificationsOpen }
    }
}

private val Tab.icon
    get() =
        when (this) {
            Tab.WORK -> PmsIcons.Work
            Tab.MY_TASKS -> PmsIcons.Tasks
            Tab.ACCOUNT -> PmsIcons.Account
        }

private val Tab.label
    get() =
        when (this) {
            Tab.WORK -> Res.string.nav_work
            Tab.MY_TASKS -> Res.string.nav_my_tasks
            Tab.ACCOUNT -> Res.string.nav_account
        }

/** Tractie's navigation bar: the brand, the main destinations as text, utilities as icons on the right. */
@Composable
private fun TopNavigation(
    current: Tab,
    unread: Int,
    notificationsOpen: Boolean,
    onSelect: (Tab) -> Unit,
    onToggleNotifications: () -> Unit,
) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.inverseContent) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.inverseBackground)
                .drawBehind { drawRect(colors.inverseBorder, Offset(0f, size.height - 1.dp.toPx())) }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .height(64.dp)
                .padding(horizontal = Space.L),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier
                    .fillMaxHeight()
                    .clickable(role = Role.Button) { onSelect(Tab.WORK) }
                    .padding(horizontal = Space.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(Res.string.app_name), style = PmsTheme.type.heading, modifier = Modifier.gradientContent())
                Box(
                    Modifier
                        .padding(horizontal = Space.M)
                        .width(1.dp)
                        .height(24.dp)
                        .background(colors.inverseBorder),
                )
                Text(stringResource(Res.string.org_name), style = PmsTheme.type.bodySmall, color = colors.inverseSubtle)
            }
            Spacer(Modifier.width(Space.XL))
            listOf(Tab.WORK, Tab.MY_TASKS).forEach { tab ->
                NavItem(selected = current == tab, onClick = { onSelect(tab) }) {
                    Text(stringResource(tab.label), style = if (current == tab) PmsTheme.type.button else PmsTheme.type.body)
                }
            }
            Spacer(Modifier.weight(1f))
            NavItem(selected = notificationsOpen, onClick = onToggleNotifications, horizontalPadding = Space.M) {
                BellIcon(unread, stringResource(Res.string.nav_notifications), highlight = if (notificationsOpen) 1f else 0f)
            }
            NavItem(selected = current == Tab.ACCOUNT, onClick = { onSelect(Tab.ACCOUNT) }, horizontalPadding = Space.M) {
                Icon(Tab.ACCOUNT.icon, stringResource(Tab.ACCOUNT.label), Modifier.gradientContent(if (current == Tab.ACCOUNT) 1f else 0f))
            }
        }
    }
}

/** The bell with the unread count; [highlight] colours it with the gradient. */
@Composable
private fun BellIcon(
    unread: Int,
    contentDescription: String?,
    highlight: Float,
) {
    Box {
        Icon(PmsIcons.Bell, contentDescription, Modifier.gradientContent(highlight))
        if (unread > 0) Badge(unread, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp))
    }
}

/** A destination in the top bar: white text, bold with a gradient bar underneath when selected. */
@Composable
private fun NavItem(
    selected: Boolean,
    onClick: () -> Unit,
    horizontalPadding: Dp = Space.L,
    content: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val bar by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    CompositionLocalProvider(LocalContentColor provides if (selected) colors.inverseContent else colors.inverseSubtle) {
        Box(
            Modifier
                .fillMaxHeight()
                .clickable(role = Role.Tab, onClick = onClick)
                .drawBehind {
                    if (bar > 0f) {
                        val height = 4.dp.toPx()
                        drawRect(Brand.horizontalGradient, Offset(0f, size.height - height), Size(size.width, height), alpha = bar)
                    }
                }.padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/**
 * The bottom bar on phones: icons with labels; the selected one in the gradient with a bar on top.
 * The bell opens the notifications flyout over the screen.
 */
@Composable
private fun BottomNavigation(
    current: Tab,
    unread: Int,
    notificationsOpen: Boolean,
    onSelect: (Tab) -> Unit,
    onToggleNotifications: () -> Unit,
) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.inverseContent) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.inverseBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .height(64.dp),
        ) {
            BottomItem(current == Tab.WORK && !notificationsOpen, stringResource(Tab.WORK.label), { onSelect(Tab.WORK) }) {
                Icon(Tab.WORK.icon, null, Modifier.gradientContent(it))
            }
            BottomItem(current == Tab.MY_TASKS && !notificationsOpen, stringResource(Tab.MY_TASKS.label), { onSelect(Tab.MY_TASKS) }) {
                Icon(Tab.MY_TASKS.icon, null, Modifier.gradientContent(it))
            }
            BottomItem(notificationsOpen, stringResource(Res.string.nav_notifications), onToggleNotifications) {
                BellIcon(unread, null, it)
            }
            BottomItem(current == Tab.ACCOUNT && !notificationsOpen, stringResource(Tab.ACCOUNT.label), { onSelect(Tab.ACCOUNT) }) {
                Icon(Tab.ACCOUNT.icon, null, Modifier.gradientContent(it))
            }
        }
    }
}

@Composable
private fun RowScope.BottomItem(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    icon: @Composable (highlight: Float) -> Unit,
) {
    val colors = PmsTheme.colors
    val bar by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    CompositionLocalProvider(LocalContentColor provides if (selected) colors.inverseContent else colors.inverseSubtle) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable(role = Role.Tab, onClick = onClick)
                .drawBehind {
                    if (bar > 0f) {
                        val width = size.width * 0.5f
                        drawRect(Brand.horizontalGradient, Offset((size.width - width) / 2, 0f), Size(width, 3.dp.toPx()), alpha = bar)
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            icon(bar)
            Spacer(Modifier.height(Space.XS))
            Text(label, style = PmsTheme.type.caption, fontWeight = if (selected) FontWeight.Bold else null, maxLines = 1)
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
        Route.Spaces -> SpacesScreen()
        is Route.Space -> SpaceScreen(route.id)
        is Route.ManageSpace -> ManageSpaceScreen(route.id)
        is Route.TaskList -> TaskListScreen(route.id, selectedTask = null)
        is Route.Task -> TaskScreen(route.id, inPane = false)
        Route.MyTasks -> MyTasksScreen()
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
