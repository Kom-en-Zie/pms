package nl.komenzie.pms.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.platform.AppHistory
import kotlin.uuid.Uuid

/** A screen of the app. Its [location] is the path shown in the browser (`#/tasks/<id>`). */
sealed interface Route {
    val location: String

    data object Spaces : Route {
        override val location = "/spaces"
    }

    data class Space(
        val id: Uuid,
    ) : Route {
        override val location = "/spaces/$id"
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

    data object MyTasks : Route {
        override val location = "/mijn-taken"
    }

    data object Notifications : Route {
        override val location = "/meldingen"
    }

    data object Account : Route {
        override val location = "/account"
    }

    companion object {
        fun parse(location: String): Route? {
            val parts = location.trim('/').split('/')

            fun id(i: Int) = parts.getOrNull(i)?.let { Uuid.parseOrNull(it) }
            return when (parts.firstOrNull()) {
                "spaces" -> {
                    when {
                        parts.size == 1 -> Spaces
                        parts.getOrNull(2) == "beheer" -> id(1)?.let(::ManageSpace)
                        else -> id(1)?.let(::Space)
                    }
                }

                "lists" -> {
                    id(1)?.let(::TaskList)
                }

                "tasks" -> {
                    id(1)?.let(::Task)
                }

                "mijn-taken" -> {
                    MyTasks
                }

                "meldingen" -> {
                    Notifications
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

/** The top-level destinations, each with its own back stack. */
enum class Tab(
    val root: Route,
) {
    WORK(Route.Spaces),
    MY_TASKS(Route.MyTasks),
    NOTIFICATIONS(Route.Notifications),
    ACCOUNT(Route.Account),
    ;

    companion object {
        fun of(root: Route) = entries.firstOrNull { it.root == root }
    }
}

/**
 * In-app navigation with a back stack per tab, kept in step with the browser history: pushing a
 * screen adds a history entry, and the browser's back button pops it.
 */
class Navigator(
    private val history: AppHistory?,
) {
    private val stacks = mutableStateMapOf<Tab, List<Route>>().apply { Tab.entries.forEach { put(it, listOf(it.root)) } }

    var tab by mutableStateOf(Tab.WORK)
        private set

    val stack: List<Route> get() = stacks.getValue(tab)

    val current: Route get() = stack.last()

    /** Whether the last change went deeper (for the direction of the transition). */
    var forward by mutableStateOf(true)
        private set

    init {
        history?.let { h ->
            Route.parse(h.currentLocation)?.let(::openDeepLink)
            h.replace(current.location)
            h.onLocationChanged { location -> onHistory(location) }
        }
    }

    fun push(route: Route) {
        if (route == current) return
        forward = true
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
        forward = true
        if (target == tab) {
            // Tapping the current tab again goes back to its start.
            if (stack.size > 1) {
                stacks[tab] = listOf(tab.root)
                history?.push(tab.root.location)
            }
            return
        }
        tab = target
        history?.push(current.location)
    }

    private fun pop() {
        forward = false
        stacks[tab] = stack.dropLast(1)
    }

    private fun onHistory(location: String) {
        val route = Route.parse(location) ?: Tab.WORK.root
        Tab.of(route)?.let { rootTab ->
            if (rootTab != tab) {
                forward = false
                tab = rootTab
                return
            }
        }
        val index = stack.lastIndexOf(route)
        forward = index < 0
        stacks[tab] = if (index >= 0) stack.take(index + 1) else stack + route
    }

    private fun openDeepLink(route: Route) {
        val rootTab = Tab.of(route)
        if (rootTab != null) {
            tab = rootTab
        } else {
            stacks[Tab.WORK] = listOf(Tab.WORK.root, route)
        }
    }
}
