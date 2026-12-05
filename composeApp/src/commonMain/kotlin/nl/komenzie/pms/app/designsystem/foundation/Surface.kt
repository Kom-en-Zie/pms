package nl.komenzie.pms.app.designsystem.foundation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/**
 * A shape with a background and the content colour for what is on it. Like a Tractie container:
 * an optional border and shadow (`shadow.elevated-*`), and hover/pressed states when clickable.
 */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = PmsTheme.colors.background,
    contentColor: Color = LocalContentColor.current,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(modifier.surface(shape, color, border, shadowElevation), propagateMinConstraints = true) { content() }
    }
}

@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = PmsTheme.colors.background,
    contentColor: Color = LocalContentColor.current,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier
                .surface(shape, color, border, shadowElevation)
                .clickable(enabled = enabled, onClick = onClick),
            propagateMinConstraints = true,
        ) { content() }
    }
}

private fun Modifier.surface(
    shape: Shape,
    color: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
): Modifier =
    this
        .then(if (shadowElevation > 0.dp) Modifier.elevation(shadowElevation, shape) else Modifier)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .background(color, shape)
        .clip(shape)

/** A soft shadow like Tractie's `shadow.elevated-1` (2 dp) and `shadow.elevated-2` (8 dp). */
fun Modifier.elevation(
    elevation: Dp,
    shape: Shape,
): Modifier = shadow(elevation, shape, clip = false, ambientColor = Color(0x29000000), spotColor = Color(0x29000000))
