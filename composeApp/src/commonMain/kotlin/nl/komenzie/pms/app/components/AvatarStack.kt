package nl.komenzie.pms.app.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

@Composable
fun AvatarStack(
    names: List<String>,
    size: Dp = 24.dp,
) {
    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
        names.take(3).forEach { name ->
            Avatar(name, size, Modifier.border(2.dp, PmsTheme.colors.background, CircleShape))
        }
    }
}
