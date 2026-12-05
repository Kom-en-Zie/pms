package nl.komenzie.pms.app.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LiveConnection
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.live_connected
import nl.komenzie.pms.app.resources.live_connecting
import nl.komenzie.pms.app.resources.live_disconnected
import org.jetbrains.compose.resources.stringResource

/** Live-update connection state; text, not colour alone. */
@Composable
fun LiveIndicator() {
    val connection by LocalGraph.current.live.connection
        .collectAsState()
    val (text, color) =
        when (connection) {
            LiveConnection.CONNECTED -> stringResource(Res.string.live_connected) to PmsTheme.colors.contentEmphasis
            LiveConnection.CONNECTING -> stringResource(Res.string.live_connecting) to PmsTheme.colors.contentSubtle
            LiveConnection.DISCONNECTED -> stringResource(Res.string.live_disconnected) to PmsTheme.colors.error
        }
    Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.size(8.dp), shape = PmsTheme.shapes.large, color = color) {}
        Spacer(Modifier.width(6.dp))
        Text(text, style = PmsTheme.type.bodySmall, color = color)
    }
}
