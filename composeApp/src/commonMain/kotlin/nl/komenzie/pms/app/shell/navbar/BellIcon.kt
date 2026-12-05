package nl.komenzie.pms.app.shell.navbar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.feedback.Badge
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.icons.PmsIcons

/** The bell with the unread count; [highlight] colours it with the gradient. */
@Composable
internal fun BellIcon(
    unread: Int,
    contentDescription: String?,
    highlight: Float,
) {
    Box {
        Icon(PmsIcons.Bell, contentDescription, Modifier.gradientContent(highlight))
        if (unread > 0) Badge(unread, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-6).dp))
    }
}
