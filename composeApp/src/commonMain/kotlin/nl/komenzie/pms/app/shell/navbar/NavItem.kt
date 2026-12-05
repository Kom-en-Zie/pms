package nl.komenzie.pms.app.shell.navbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.navigation.Tab

/** A destination in the top bar: white text, bold with a gradient bar underneath when selected. */
@Composable
internal fun NavItem(
    selected: Boolean,
    onClick: () -> Unit,
    horizontalPadding: Dp = Space.L,
    content: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val bar by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    CompositionLocalProvider(LocalContentColor provides if (selected) colors.inverseContent else colors.inverseSubtle) {
        Box(
            Modifier
                .fillMaxHeight()
                .clickable(role = Role.Tab, onClick = onClick)
                .drawBehind {
                    if (bar > 0f) {
                        // Rounded on top only, with a radius as large as the bar is thick.
                        val height = 4.dp.toPx()
                        val corner = CornerRadius(height)
                        val shape =
                            RoundRect(
                                Rect(Offset(0f, size.height - height), Size(size.width, height)),
                                topLeft = corner,
                                topRight = corner,
                            )
                        drawPath(Path().apply { addRoundRect(shape) }, Brand.horizontalGradient, alpha = bar)
                    }
                }.padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}
