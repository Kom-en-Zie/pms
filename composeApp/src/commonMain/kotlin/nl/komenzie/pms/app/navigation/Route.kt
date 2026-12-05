package nl.komenzie.pms.app.navigation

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

    /** A task's comments and history as a screen of their own; on wide screens they are beside the task. */
    data class TaskComments(
        val id: Uuid,
    ) : Route {
        override val location = "/tasks/$id/reacties"
    }

    /**
     * Someone's profile: a modal over the screen it was opened from, with an entry in the browser's
     * history so the back button closes it.
     */
    data class Person(
        val id: Uuid,
    ) : Route {
        override val location = "/mensen/$id"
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
                    id(1)?.let { if (parts.getOrNull(2) == "reacties") TaskComments(it) else Task(it) }
                }

                "mensen" -> {
                    id(1)?.let(::Person)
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
