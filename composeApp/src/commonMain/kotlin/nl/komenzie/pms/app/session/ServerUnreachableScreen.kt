package nl.komenzie.pms.app.session

import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.error_server_unreachable
import org.jetbrains.compose.resources.stringResource

@Composable
fun ServerUnreachableScreen(onRetry: () -> Unit) {
    CenteredColumn {
        Text(stringResource(Res.string.error_server_unreachable), textAlign = TextAlign.Center)
        Button(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(Res.string.action_retry)) }
    }
}
