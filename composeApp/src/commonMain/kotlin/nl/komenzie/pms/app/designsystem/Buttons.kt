package nl.komenzie.pms.app.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Tractie's button levels: one primary action per screen, secondary next to it, tertiary for the rest. */
enum class ButtonLevel { Primary, Secondary, Tertiary }

/**
 * A Tractie button: 40 dp high, 3 dp corners, bold 16 sp text, 20 dp side padding.
 * Primary carries the brand accent (see Accent.kt); [destructive] makes it red.
 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    level: ButtonLevel = ButtonLevel.Primary,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = PmsTheme.colors
    val onBlack = accentOnBlack()
    val accent = enabled && level == ButtonLevel.Primary && !destructive
    val fill: Brush? =
        when {
            level != ButtonLevel.Primary -> null
            !enabled -> SolidColor(colors.emphasisSecondary)
            destructive -> SolidColor(colors.error)
            onBlack -> SolidColor(Brand.Black)
            else -> Brand.gradient
        }
    val contentColor =
        when {
            !enabled -> colors.placeholder
            level == ButtonLevel.Primary && destructive -> colors.onError
            level == ButtonLevel.Primary -> if (onBlack) Brand.White else Brand.OnGradient
            destructive -> colors.error
            else -> colors.contentEmphasis
        }
    val borderColor =
        when {
            level != ButtonLevel.Secondary -> null
            !enabled -> colors.border
            destructive -> colors.error
            else -> colors.contentEmphasis
        }
    val shape = PmsTheme.shapes.small
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier
                .minimumTouchTarget()
                .clip(shape)
                .then(if (fill != null) Modifier.background(fill) else Modifier)
                .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                .padding(horizontal = if (level == ButtonLevel.Tertiary) Space.M else 20.dp, vertical = Space.S),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(PmsTheme.type.button) {
                Row(
                    if (accent && onBlack) Modifier.gradientContent() else Modifier,
                    horizontalArrangement = Arrangement.spacedBy(Space.S),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/** A text-only (tertiary) button, for actions in dialogs, rows and toasts. */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier, enabled, ButtonLevel.Tertiary, destructive, content)

/** A secondary button: outlined. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier, enabled, ButtonLevel.Secondary, destructive, content)

/** A button with a leading icon and a text label. */
@Composable
fun Button(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    level: ButtonLevel = ButtonLevel.Primary,
    destructive: Boolean = false,
) = Button(onClick, modifier, enabled, level, destructive) {
    if (icon != null) Icon(icon, null, Modifier.size(20.dp))
    Text(text)
}

/** An icon-only tertiary button: 40 dp square with a 48 dp touch target. Give the icon a description. */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val color = if (enabled) LocalContentColor.current else PmsTheme.colors.placeholder
    CompositionLocalProvider(LocalContentColor provides color) {
        Box(
            modifier
                .minimumTouchTarget()
                .size(40.dp)
                .clip(PmsTheme.shapes.small)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

/**
 * The floating main action on compact screens (Tractie's floating stack): a primary button with
 * an icon, lifted with `shadow.elevated-2`.
 */
@Composable
fun AccentFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.elevation(8.dp, PmsTheme.shapes.small)) {
        Button(onClick, Modifier.heightIn(min = 48.dp)) {
            Icon(icon, null, Modifier.size(20.dp))
            Text(text)
        }
    }
}
