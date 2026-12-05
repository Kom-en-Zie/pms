package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.OutlinedButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.error_server_unreachable
import org.jetbrains.compose.resources.stringResource

@Composable
fun ErrorState(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(Space.XL),
        verticalArrangement = Arrangement.spacedBy(Space.M, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InlineMessage(stringResource(Res.string.error_server_unreachable), MessageKind.Error, Modifier.widthIn(max = 480.dp))
        OutlinedButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
    }
}
