package nl.komenzie.pms.app.designsystem.input

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.accentOnBlack
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * Tractie's toggle: a 40 × 20 switch. On, it shows the accent: a gradient knob on black (light
 * theme) or a black knob on the gradient (dark theme).
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PmsTheme.colors
    val onBlack = accentOnBlack()
    val knobOffset by animateDpAsState(if (checked) 20.dp else 0.dp, Motion.fast())
    val offTrack = if (colors.isDark) Color(0xFF75767C) else Color(0xFF919197)
    val toggle =
        if (onCheckedChange != null) {
            Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
        } else {
            Modifier
        }
    Box(
        modifier
            .minimumTouchTarget()
            .clip(PmsTheme.shapes.medium)
            .then(toggle)
            .padding(Space.XS),
        contentAlignment = Alignment.Center,
    ) {
        val track =
            when {
                !checked -> SolidColor(if (enabled) offTrack else colors.border)
                onBlack -> SolidColor(if (enabled) Brand.Black else colors.borderInput)
                else -> if (enabled) Brand.gradient else SolidColor(colors.borderInput)
            }
        Box(
            Modifier
                .size(40.dp, 20.dp)
                .clip(CircleShape)
                .background(track),
        ) {
            val knob =
                when {
                    !checked -> SolidColor(Color.White)
                    onBlack -> Brand.gradient
                    else -> SolidColor(Brand.OnGradient)
                }
            Box(
                Modifier
                    .offset(x = knobOffset + 2.dp, y = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(knob),
            )
        }
    }
}
