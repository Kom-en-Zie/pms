package nl.komenzie.pms.app.designsystem.button

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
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
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.accentOnBlack
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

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
