package nl.komenzie.pms.app.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * State for one screen, with its own coroutine scope that is cancelled when the screen leaves the
 * composition (so live-update listeners don't pile up).
 */
@Composable
fun <T> rememberModel(
    vararg keys: Any?,
    create: (CoroutineScope) -> T,
): T {
    val scope = remember(*keys) { CoroutineScope(SupervisorJob() + Dispatchers.Main) }
    DisposableEffect(scope) { onDispose { scope.cancel() } }
    return remember(scope) { create(scope) }
}
