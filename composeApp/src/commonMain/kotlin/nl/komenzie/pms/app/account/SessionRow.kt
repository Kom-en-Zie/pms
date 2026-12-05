package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_last_seen
import nl.komenzie.pms.app.resources.account_this_device
import nl.komenzie.pms.app.resources.action_logout
import nl.komenzie.pms.shared.user.SessionDto
import org.jetbrains.compose.resources.stringResource

/** A device the user is logged in on, with a button to log it out (not for this device). */
@Composable
internal fun SessionRow(
    session: SessionDto,
    onRevoke: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .widthIn(max = ReadableWidth)
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (session.current) stringResource(Res.string.account_this_device) else browserName(session.userAgent),
                style = PmsTheme.type.body,
            )
            Text(
                stringResource(Res.string.account_last_seen, formatRelative(session.lastSeenAt)),
                style = PmsTheme.type.caption,
                color = PmsTheme.colors.contentSubtle,
            )
        }
        if (!session.current) TextButton(onClick = onRevoke) { Text(stringResource(Res.string.action_logout)) }
    }
}

/** A readable name for a device from its user agent. */
private fun browserName(userAgent: String?): String {
    val agent = userAgent.orEmpty()
    val browser =
        when {
            "Edg/" in agent -> "Edge"
            "Firefox/" in agent -> "Firefox"
            "Chrome/" in agent -> "Chrome"
            "Safari/" in agent -> "Safari"
            else -> agent.take(40).ifEmpty { "?" }
        }
    val os =
        when {
            "iPhone" in agent || "iPad" in agent -> "iOS"
            "Android" in agent -> "Android"
            "Mac OS" in agent -> "macOS"
            "Windows" in agent -> "Windows"
            "Linux" in agent -> "Linux"
            else -> null
        }
    return listOfNotNull(browser, os).joinToString(" · ")
}
