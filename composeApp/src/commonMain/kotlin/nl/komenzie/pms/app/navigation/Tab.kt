package nl.komenzie.pms.app.navigation

import kotlin.uuid.Uuid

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
