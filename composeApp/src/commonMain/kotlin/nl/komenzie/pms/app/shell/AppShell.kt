package nl.komenzie.pms.app.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.layout.isExpanded
import nl.komenzie.pms.app.designsystem.overlay.ToastHost
import nl.komenzie.pms.app.designsystem.overlay.ToastHostState
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.shell.navbar.BottomNavigation
import nl.komenzie.pms.app.shell.navbar.NavBarState
import nl.komenzie.pms.app.shell.navbar.TopNavigation
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.WellKnownIds
import kotlin.uuid.Uuid

/**
 * The frame around every screen, after Tractie's navigation bar: a black bar at the top on wider
 * windows, at the bottom (within thumb reach) on phones. Plus toasts and quick transitions.
 */
@Composable
fun AppShell(onLogout: () -> Unit) {
    val graph = LocalGraph.current
    val nav = graph.navigator
    val unread by graph.unread.collectAsState()
    val keyboardOpen by graph.platform.keyboardOpen.collectAsState()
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
                if (docked) DockedNotifications(notificationsOpen, closeNotifications)
            }
            if (!docked) OverlayNotifications(notificationsOpen, closeNotifications)
            ToastHost(toasts, Modifier.align(Alignment.BottomCenter))
        }
        // While typing, the room above the keyboard goes to what is being typed in.
        if (!docked && !keyboardOpen) BottomNavigation(bar)
    }
}
