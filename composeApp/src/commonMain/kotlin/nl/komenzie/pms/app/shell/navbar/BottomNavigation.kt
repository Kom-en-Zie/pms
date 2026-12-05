package nl.komenzie.pms.app.shell.navbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.navigation.Tab
import org.jetbrains.compose.resources.stringResource

/** The tabs at the bottom on narrower screens, within thumb reach: icons with labels. */
@Composable
internal fun BottomNavigation(bar: NavBarState) {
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
