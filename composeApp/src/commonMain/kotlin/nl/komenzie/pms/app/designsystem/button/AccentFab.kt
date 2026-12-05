package nl.komenzie.pms.app.designsystem.button

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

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
