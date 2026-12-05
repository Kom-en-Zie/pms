package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/** Tractie's tile: a white block with a thin border and 12 dp corners; clickable when [onClick] is set. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PmsTheme.colors
    val shape = PmsTheme.shapes.large
    val fill by animateColorAsState(if (selected) colors.selected else colors.elevated1, Motion.fast())
    Column(
        modifier
            .clip(shape)
            .background(fill)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.contentEmphasis else colors.border, shape)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}
