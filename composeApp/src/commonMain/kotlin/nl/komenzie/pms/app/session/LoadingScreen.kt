package nl.komenzie.pms.app.session

import androidx.compose.runtime.Composable
import nl.komenzie.pms.app.designsystem.feedback.CircularProgressIndicator
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoadingScreen() {
    CenteredColumn {
        CircularProgressIndicator()
        Text(stringResource(Res.string.loading))
    }
}
