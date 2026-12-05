package nl.komenzie.pms.app.designsystem.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Radius
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * Tractie's segmented control: a few options side by side, one of which is always chosen. The
 * chosen segment is filled grey (`emphasis.secondary`).
 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> Unit,
) {
    val colors = PmsTheme.colors
    val segmentShape = RoundedCornerShape(Radius.M - Space.XXS)
    Row(
        modifier
            .minimumTouchTarget()
            .border(1.dp, colors.borderEmphasis, PmsTheme.shapes.medium)
            .padding(Space.XXS)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.XXS),
    ) {
        options.forEach { option ->
            val chosen = option == selected
            CompositionLocalProvider(LocalContentColor provides if (chosen) colors.contentEmphasis else colors.contentSubtle) {
                Box(
                    Modifier
                        .clip(segmentShape)
                        .background(if (chosen) colors.emphasisSecondary else Color.Transparent)
                        .selectable(chosen, role = Role.RadioButton, onClick = { onSelect(option) })
                        .heightIn(min = 36.dp)
                        .padding(horizontal = Space.M),
                    contentAlignment = Alignment.Center,
                ) {
                    ProvideTextStyle(PmsTheme.type.bodySmall) { label(option) }
                }
            }
        }
    }
}
