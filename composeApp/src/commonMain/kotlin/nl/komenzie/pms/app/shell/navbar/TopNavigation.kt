package nl.komenzie.pms.app.shell.navbar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.nav_notifications
import nl.komenzie.pms.app.spaces.switcher.SpaceSwitcher
import org.jetbrains.compose.resources.stringResource

/**
 * Tractie's navigation bar, always black: the space switcher ("PMS | space"), the tabs as text
 * when there is room ([withTabs]), and the bell and account on the right.
 */
@Composable
internal fun TopNavigation(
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
