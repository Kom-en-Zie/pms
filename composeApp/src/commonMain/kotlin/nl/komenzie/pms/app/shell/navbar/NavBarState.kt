package nl.komenzie.pms.app.shell.navbar

import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.resources.nav_home
import nl.komenzie.pms.app.resources.nav_my_work
import nl.komenzie.pms.app.resources.nav_projects
import nl.komenzie.pms.app.resources.nav_sections
import nl.komenzie.pms.app.resources.nav_settings
import nl.komenzie.pms.shared.space.SpaceDto
import kotlin.uuid.Uuid

/** What the navigation bars show and do. */
internal class NavBarState(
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

internal val Tab.icon
    get() =
        when (this) {
            Tab.HOME -> PmsIcons.Home
            Tab.SECTIONS -> PmsIcons.Section
            Tab.PROJECTS -> PmsIcons.Event
            Tab.MY_WORK -> PmsIcons.Tasks
            Tab.SETTINGS -> PmsIcons.Settings
            Tab.ACCOUNT -> PmsIcons.Account
        }

internal val Tab.label
    get() =
        when (this) {
            Tab.HOME -> Res.string.nav_home
            Tab.SECTIONS -> Res.string.nav_sections
            Tab.PROJECTS -> Res.string.nav_projects
            Tab.MY_WORK -> Res.string.nav_my_work
            Tab.SETTINGS -> Res.string.nav_settings
            Tab.ACCOUNT -> Res.string.nav_account
        }
