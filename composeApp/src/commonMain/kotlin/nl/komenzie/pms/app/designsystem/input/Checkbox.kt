package nl.komenzie.pms.app.designsystem.input

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/** Tractie's checkbox: a 20 dp box with 3 dp corners, filled black (white in dark mode) when checked. */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PmsTheme.colors
    val fill by animateColorAsState(
        when {
            !checked -> colors.input
            enabled -> colors.interactive
            else -> colors.borderInput
        },
        Motion.fast(),
    )
    val border by animateColorAsState(
        when {
            !enabled -> colors.border
            checked -> colors.interactive
            else -> colors.borderInput
        },
        Motion.fast(),
    )
    val toggle =
        if (onCheckedChange != null) {
            Modifier.toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
        } else {
            Modifier
        }
    Box(
        modifier
            .minimumTouchTarget()
            .size(40.dp)
            .clip(PmsTheme.shapes.medium)
            .then(toggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .background(fill, PmsTheme.shapes.small)
                .border(1.5.dp, border, PmsTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(checked, enter = scaleIn(Motion.fast()) + fadeIn(Motion.fast()), exit = fadeOut(Motion.fast())) {
                Icon(PmsIcons.Check, null, Modifier.size(16.dp), tint = colors.onInteractive)
            }
        }
    }
}
