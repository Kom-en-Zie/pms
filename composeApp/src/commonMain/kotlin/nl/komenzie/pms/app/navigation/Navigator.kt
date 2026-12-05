package nl.komenzie.pms.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.platform.AppHistory
import nl.komenzie.pms.shared.api.WellKnownIds
import kotlin.uuid.Uuid

/**
 * In-app navigation with a back stack per tab, kept in step with the browser history: pushing a
 * screen adds a history entry, and the browser's back button pops it.
 */
class Navigator(
    private val history: AppHistory?,
) {
    /** The space everything is shown for; the global space shows all of Kom en Zie. */
    var space by mutableStateOf(WellKnownIds.GLOBAL_SPACE)
        private set

    private val stacks = mutableStateMapOf<Tab, List<Route>>()

    /**
     * Per tab, how many screens below the top of its stack the browser's back button reaches, entry
     * by entry. Switching tabs, a reload or a deep link breaks that chain: the entry behind is then
     * another tab's, or not this app's at all.
     */
    private val linked = mutableMapOf<Tab, Int>()

    var tab by mutableStateOf(Tab.HOME)
        private set

    val stack: List<Route> get() = stacks.getValue(tab)

    val current: Route get() = stack.last()

    /** Which way the last change went, for the screen transition. */
    var direction by mutableStateOf(Direction.FORWARD)
        private set

    init {
        resetStacks()
        history?.let { h ->
            Route.parse(h.currentLocation)?.let(::openDeepLink)
            h.replace(current.location)
            h.onLocationChanged { location -> onHistory(location) }
        }
    }

    private fun resetStacks() {
        Tab.entries.forEach {
            stacks[it] = listOf(it.root(space))
            linked[it] = 0
        }
    }

    /** Shows another space: every tab starts again at that space's page, on [target] (by default the current tab). */
    fun selectSpace(
        id: Uuid,
        target: Tab = tab.takeIf { it != Tab.ACCOUNT } ?: Tab.HOME,
    ) {
        if (id == space && target == tab && stack.size == 1) return
        direction = Direction.NONE
        space = id
        resetStacks()
        tab = target
        history?.push(current.location)
    }

    fun push(route: Route) {
        if (route == current) return
        direction = Direction.FORWARD
        stacks[tab] = stack + route
        linked[tab] = linked.getValue(tab) + 1
        history?.push(route.location)
    }

    /** Replaces the current screen (e.g. after deleting what it showed). */
    fun replace(route: Route) {
        stacks[tab] = stack.dropLast(1) + route
        history?.replace(route.location)
    }

    /** Goes back one screen in this tab. */
    fun back() {
        if (stack.size <= 1) return
        goBack(1)
    }

    /**
     * Leaves [route] together with what was opened from it, such as the task shown beside a list,
     * in one move.
     */
    fun leave(route: Route) {
        val index = stack.lastIndexOf(route)
        // Not on the stack, or the start page of the tab: nothing to leave.
        if (index < 1) return
        goBack(stack.size - index)
    }

    /**
     * Back arrows go down this tab's stack. Through the browser's history when its entries are those
     * screens, so its forward button still works; otherwise here, and the current entry becomes the
     * screen below.
     */
    private fun goBack(steps: Int) {
        if (history != null && steps <= linked.getValue(tab)) {
            // onHistory pops the stack once the browser has gone back.
            history.back(steps)
            return
        }
        direction = Direction.BACK
        stacks[tab] = stack.dropLast(steps)
        linked[tab] = 0
        history?.replace(current.location)
    }

    fun select(target: Tab) {
        if (target == tab) {
            // Tapping the current tab again goes back to its start.
            if (stack.size > 1) {
                direction = Direction.BACK
                stacks[tab] = listOf(tab.root(space))
                linked[tab] = 0
                history?.push(current.location)
            }
            return
        }
        direction = sideways(target)
        tab = target
        linked[tab] = 0
        history?.push(current.location)
    }

    /** A tab to the right of the current one comes in from the right, one to the left from the left. */
    private fun sideways(target: Tab) = if (target.ordinal > tab.ordinal) Direction.FORWARD else Direction.BACK

    private fun onHistory(location: String) {
        val route = Route.parse(location) ?: Tab.HOME.root(space)
        Tab.of(route)?.let { rootTab ->
            val pageSpace = route.spaceOfPage
            if (pageSpace != null && pageSpace != space) {
                direction = Direction.NONE
                space = pageSpace
                resetStacks()
                tab = rootTab
                return
            }
            if (rootTab != tab) {
                direction = sideways(rootTab)
                tab = rootTab
                return
            }
        }
        val index = stack.lastIndexOf(route)
        direction = if (index < 0) Direction.FORWARD else Direction.BACK
        linked[tab] = if (index >= 0) maxOf(0, linked.getValue(tab) - (stack.size - 1 - index)) else linked.getValue(tab) + 1
        stacks[tab] = if (index >= 0) stack.take(index + 1) else stack + route
    }

    private fun openDeepLink(route: Route) {
        val rootTab = Tab.of(route)
        if (rootTab != null) {
            route.spaceOfPage?.let {
                space = it
                resetStacks()
            }
            tab = rootTab
        } else {
            // A reload or link: the screens below have no entry in the browser's history.
            val below = if (route is Route.TaskComments) listOf(Route.Task(route.id)) else emptyList()
            stacks[Tab.HOME] = listOf(Tab.HOME.root(space)) + below + route
        }
    }
}
