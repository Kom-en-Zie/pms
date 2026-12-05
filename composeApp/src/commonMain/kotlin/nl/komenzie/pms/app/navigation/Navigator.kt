package nl.komenzie.pms.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.platform.AppHistory
import nl.komenzie.pms.shared.api.WellKnownIds
import kotlin.uuid.Uuid

/** A screen of the app. Its [location] is the path shown in the browser (`#/tasks/<id>`). */
sealed interface Route {
    val location: String

    /** A space's start page; for the global space, all of Kom en Zie. */
    data class Home(
        val space: Uuid,
    ) : Route {
        override val location = "/spaces/$space"
    }

    data class Sections(
        val space: Uuid,
    ) : Route {
        override val location = "/spaces/$space/secties"
    }

    data class Projects(
        val space: Uuid,
    ) : Route {
        override val location = "/spaces/$space/projecten"
    }

    data class MyWork(
        val space: Uuid,
    ) : Route {
        override val location = "/spaces/$space/mijn-werk"
    }

    data class ManageSpace(
        val id: Uuid,
    ) : Route {
        override val location = "/spaces/$id/beheer"
    }

    data class TaskList(
        val id: Uuid,
    ) : Route {
        override val location = "/lists/$id"
    }

    data class Task(
        val id: Uuid,
    ) : Route {
        override val location = "/tasks/$id"
    }

    data object Account : Route {
        override val location = "/account"
    }

    companion object {
        fun parse(location: String): Route? {
            val parts = location.trim('/').split('/')

            fun id(i: Int) = parts.getOrNull(i)?.let { Uuid.parseOrNull(it) }
            return when (parts.firstOrNull()) {
                "", "spaces" -> {
                    val space = id(1) ?: WellKnownIds.GLOBAL_SPACE
                    when (parts.getOrNull(2)) {
                        "secties" -> Sections(space)
                        "projecten" -> Projects(space)
                        "mijn-werk" -> MyWork(space)
                        "beheer" -> ManageSpace(space)
                        else -> Home(space)
                    }
                }

                "lists" -> {
                    id(1)?.let(::TaskList)
                }

                "tasks" -> {
                    id(1)?.let(::Task)
                }

                // Older links.
                "mijn-taken" -> {
                    MyWork(WellKnownIds.GLOBAL_SPACE)
                }

                "account" -> {
                    Account
                }

                else -> {
                    null
                }
            }
        }
    }
}

/** The space a tab's start page shows, if [this] is one. */
val Route.spaceOfPage: Uuid?
    get() =
        when (this) {
            is Route.Home -> space
            is Route.Sections -> space
            is Route.Projects -> space
            is Route.MyWork -> space
            is Route.ManageSpace -> id
            else -> null
        }

/** How the screen changed: deeper or to a tab on the right (forward), back, or neither (another space). */
enum class Direction { FORWARD, BACK, NONE }

/**
 * The tabs of the navigation bar, each with its own back stack, for the selected space. Declared
 * in the order of the bar (account is the button on the far right): transitions follow it.
 */
enum class Tab {
    HOME,
    SECTIONS,
    PROJECTS,
    MY_WORK,
    SETTINGS,

    /** Not in the bar: opened with the account button. */
    ACCOUNT,
    ;

    fun root(space: Uuid): Route =
        when (this) {
            HOME -> Route.Home(space)
            SECTIONS -> Route.Sections(space)
            PROJECTS -> Route.Projects(space)
            MY_WORK -> Route.MyWork(space)
            SETTINGS -> Route.ManageSpace(space)
            ACCOUNT -> Route.Account
        }

    companion object {
        /** The tab whose start page [route] is. */
        fun of(route: Route): Tab? =
            when (route) {
                is Route.Home -> HOME
                is Route.Sections -> SECTIONS
                is Route.Projects -> PROJECTS
                is Route.MyWork -> MY_WORK
                is Route.ManageSpace -> SETTINGS
                Route.Account -> ACCOUNT
                else -> null
            }
    }
}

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
        Tab.entries.forEach { stacks[it] = listOf(it.root(space)) }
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
        history?.push(route.location)
    }

    /** Replaces the current screen (e.g. after deleting what it showed). */
    fun replace(route: Route) {
        stacks[tab] = stack.dropLast(1) + route
        history?.replace(route.location)
    }

    /** Goes back one screen; the browser's history follows. */
    fun back() {
        if (stack.size <= 1) return
        if (history != null) history.back() else pop()
    }

    fun select(target: Tab) {
        if (target == tab) {
            // Tapping the current tab again goes back to its start.
            if (stack.size > 1) {
                direction = Direction.BACK
                stacks[tab] = listOf(tab.root(space))
                history?.push(current.location)
            }
            return
        }
        direction = sideways(target)
        tab = target
        history?.push(current.location)
    }

    /** A tab to the right of the current one comes in from the right, one to the left from the left. */
    private fun sideways(target: Tab) = if (target.ordinal > tab.ordinal) Direction.FORWARD else Direction.BACK

    private fun pop() {
        direction = Direction.BACK
        stacks[tab] = stack.dropLast(1)
    }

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
            stacks[Tab.HOME] = listOf(Tab.HOME.root(space), route)
        }
    }
}
