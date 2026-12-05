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
import nl.komenzie.pms.app.data.valueOrNull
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
import nl.komenzie.pms.app.navigation.Direction
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.notifications.NotificationsPanel
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.resources.nav_home
import nl.komenzie.pms.app.resources.nav_my_work
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.resources.nav_projects
import nl.komenzie.pms.app.resources.nav_sections
import nl.komenzie.pms.app.resources.nav_settings
import nl.komenzie.pms.app.resources.task_select_hint
import nl.komenzie.pms.app.spaces.ListsScreen
import nl.komenzie.pms.app.spaces.SpaceHomeScreen
import nl.komenzie.pms.app.spaces.SpaceSwitcher
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.app.tasks.TaskScreen
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.space.SpaceDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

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

    // Everything is shown for one space, picked with the switcher in the bar; Instellingen only
    // for those who manage it.
    val spacesModel = rememberModel { spacesResource(graph, it) }
    val spacesLoad by spacesModel.state.collectAsState()
    val spaces = spacesLoad.valueOrNull
    val canManage = spaces?.firstOrNull { it.id == nav.space }?.myPermission == PermissionLevel.MANAGE
    LaunchedEffect(spaces, nav.space) {
        // The space was deleted or access to it was taken away.
        if (spaces != null && spaces.none { it.id == nav.space }) nav.selectSpace(WellKnownIds.GLOBAL_SPACE, Tab.HOME)
    }
    LaunchedEffect(spaces, nav.space, nav.tab) {
        if (spaces != null && nav.tab == Tab.SETTINGS && !canManage) nav.select(Tab.HOME)
    }
    val tabs = listOf(Tab.HOME, Tab.SECTIONS, Tab.PROJECTS, Tab.MY_WORK) + if (canManage) listOf(Tab.SETTINGS) else emptyList()

    // Notifications are a flyout, not a page: docked beside the screen when there is room (like a
    // task beside its list), otherwise sliding in over it.
    var notificationsOpen by rememberSaveable { mutableStateOf(false) }
    val docked = isExpanded()
    val closeNotifications = { notificationsOpen = false }
    val selectTab = { tab: Tab ->
        if (!docked) notificationsOpen = false
        nav.select(tab)
    }
    val selectSpace = { id: Uuid ->
        if (!docked) notificationsOpen = false
        nav.selectSpace(id)
    }
    val bar =
        NavBarState(
            spaces = spaces.orEmpty(),
            space = nav.space,
            tabs = tabs,
            current = nav.tab,
            unread = unread,
            notificationsOpen = notificationsOpen,
            onSelectSpace = selectSpace,
            onSelectTab = selectTab,
            onToggleNotifications = { notificationsOpen = !notificationsOpen },
        )
    Column(Modifier.fillMaxSize().background(PmsTheme.colors.background)) {
        TopNavigation(bar, withTabs = docked)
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
        if (!docked) BottomNavigation(bar)
    }
}

/** What the navigation bars show and do. */
private class NavBarState(
    val spaces: List<SpaceDto>,
    val space: Uuid,
    val tabs: List<Tab>,
    val current: Tab,
    val unread: Int,
    val notificationsOpen: Boolean,
    val onSelectSpace: (Uuid) -> Unit,
    val onSelectTab: (Tab) -> Unit,
    val onToggleNotifications: () -> Unit,
)

private val Tab.icon
    get() =
        when (this) {
            Tab.HOME -> PmsIcons.Home
            Tab.SECTIONS -> PmsIcons.Section
            Tab.PROJECTS -> PmsIcons.Event
            Tab.MY_WORK -> PmsIcons.Tasks
            Tab.SETTINGS -> PmsIcons.Settings
            Tab.ACCOUNT -> PmsIcons.Account
        }

private val Tab.label
    get() =
        when (this) {
            Tab.HOME -> Res.string.nav_home
            Tab.SECTIONS -> Res.string.nav_sections
            Tab.PROJECTS -> Res.string.nav_projects
            Tab.MY_WORK -> Res.string.nav_my_work
            Tab.SETTINGS -> Res.string.nav_settings
            Tab.ACCOUNT -> Res.string.nav_account
        }

/**
 * Tractie's navigation bar, always black: the space switcher ("PMS | space"), the tabs as text
 * when there is room ([withTabs]), and the bell and account on the right.
 */
@Composable
private fun TopNavigation(
    bar: NavBarState,
    withTabs: Boolean,
) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.inverseContent) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.inverseBackground)
                .drawBehind { drawRect(colors.inverseBorder, Offset(0f, size.height - 1.dp.toPx())) }
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .height(if (withTabs) 64.dp else 56.dp)
                .padding(horizontal = if (withTabs) Space.L else Space.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpaceSwitcher(bar.spaces, bar.space, modal = !withTabs, onSelect = bar.onSelectSpace, modifier = Modifier.fillMaxHeight())
            if (withTabs) {
                Spacer(Modifier.width(Space.L))
                bar.tabs.forEach { tab ->
                    val selected = bar.current == tab
                    NavItem(selected = selected, onClick = { bar.onSelectTab(tab) }, horizontalPadding = Space.M) {
                        Text(stringResource(tab.label), style = if (selected) PmsTheme.type.button else PmsTheme.type.body, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            NavItem(selected = bar.notificationsOpen, onClick = bar.onToggleNotifications, horizontalPadding = Space.M) {
                BellIcon(bar.unread, stringResource(Res.string.nav_notifications), highlight = if (bar.notificationsOpen) 1f else 0f)
            }
            val account = bar.current == Tab.ACCOUNT
            NavItem(selected = account, onClick = { bar.onSelectTab(Tab.ACCOUNT) }, horizontalPadding = Space.M) {
                Icon(Tab.ACCOUNT.icon, stringResource(Tab.ACCOUNT.label), Modifier.gradientContent(if (account) 1f else 0f))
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

/** The tabs at the bottom on narrower screens, within thumb reach: icons with labels. */
@Composable
private fun BottomNavigation(bar: NavBarState) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides colors.inverseContent) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.inverseBackground)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .height(64.dp),
        ) {
            bar.tabs.forEach { tab ->
                BottomItem(bar.current == tab, stringResource(tab.label), { bar.onSelectTab(tab) }) {
                    Icon(tab.icon, null, Modifier.gradientContent(it))
                }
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
