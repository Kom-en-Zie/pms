package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.data.Load
import nl.komenzie.pms.app.designsystem.theme.Motion

/**
 * Shows loading, error or content. Switching is a quick cross-fade; once content is shown, later
 * refreshes update it in place without flashing back to a spinner.
 */
@Composable
fun <T> LoadContent(
    load: Load<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = load,
        contentKey = { it::class },
        transitionSpec = { fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast()) },
        modifier = modifier,
    ) { state ->
        when (state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is Load.Failed -> ErrorState(onRetry)
            is Load.Ready -> content(state.value)
        }
    }
}
