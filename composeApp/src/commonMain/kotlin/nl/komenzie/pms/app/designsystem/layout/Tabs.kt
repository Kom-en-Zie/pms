package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/** Tractie's tabs: 14 sp labels 24 dp apart; the selected one is bold with a bar underneath. */
@Composable
fun PrimaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Dp = pageMargin(),
    tabs: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    Box(modifier.fillMaxWidth().drawBehind { drawRect(colors.border, Offset(0f, size.height - 1.dp.toPx())) }) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = edgePadding),
            horizontalArrangement = Arrangement.spacedBy(Space.XL),
        ) { tabs() }
    }
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val bar by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    val color by animateColorAsState(if (selected) colors.contentEmphasis else colors.contentSubtle, Motion.fast())
    val brush = if (colors.isDark) Brand.horizontalGradient else SolidColor(colors.contentEmphasis)
    CompositionLocalProvider(LocalContentColor provides color) {
        Box(
            modifier
                .clickable(role = Role.Tab, onClick = onClick)
                .heightIn(min = 48.dp)
                .drawBehind {
                    if (bar > 0f) {
                        val height = 2.dp.toPx()
                        drawRect(brush, Offset(0f, size.height - height), Size(size.width, height), alpha = bar)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            ProvideTextStyle(if (selected) PmsTheme.type.label else PmsTheme.type.bodySmall) { text() }
        }
    }
}
