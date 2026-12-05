package nl.komenzie.pms.app.designsystem.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

@Composable
internal fun ChipLayout(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    label: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val shape = PmsTheme.shapes.pill
    val content =
        when {
            !enabled -> colors.placeholder
            selected -> colors.onInteractive
            else -> colors.content
        }
    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier
                .clip(shape)
                .background(if (selected) colors.interactive else Color.Transparent)
                .border(1.dp, if (selected) colors.interactive else colors.borderEmphasis, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 32.dp)
                .padding(start = if (leading != null) Space.S else Space.M, end = if (trailing != null) Space.S else Space.M),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProvideTextStyle(PmsTheme.type.bodySmall) {
                if (leading != null) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { leading() }
                label()
                if (trailing != null) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { trailing() }
            }
        }
    }
}
