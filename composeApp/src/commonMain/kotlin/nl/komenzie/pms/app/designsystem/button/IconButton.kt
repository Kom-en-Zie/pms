package nl.komenzie.pms.app.designsystem.button

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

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
