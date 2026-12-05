package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.foundation.minimumTouchTarget
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_close
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.resume

/**
 * Short messages at the bottom of the screen (Tractie's message toast). A new message replaces
 * the one shown; [show] returns whether its action was used.
 */
@Stable
class ToastHostState {
    private val mutex = Mutex()

    var current by mutableStateOf<ToastData?>(null)
        private set

    suspend fun show(
        text: String,
        actionLabel: String? = null,
        long: Boolean = false,
    ): Boolean =
        mutex.withLock {
            try {
                suspendCancellableCoroutine { continuation -> current = ToastData(text, actionLabel, long, continuation) }
            } finally {
                current = null
            }
        }
}

class ToastData internal constructor(
    val text: String,
    val actionLabel: String?,
    val long: Boolean,
    private val continuation: CancellableContinuation<Boolean>,
) {
    fun performAction() {
        if (continuation.isActive) continuation.resume(true)
    }

    fun dismiss() {
        if (continuation.isActive) continuation.resume(false)
    }
}

@Composable
fun ToastHost(
    state: ToastHostState,
    modifier: Modifier = Modifier,
) {
    val data = state.current
    LaunchedEffect(data) {
        if (data != null) {
            delay(if (data.long) 8000 else 4000)
            data.dismiss()
        }
    }
    AnimatedVisibility(
        visible = data != null,
        enter = fadeIn(Motion.fast()) + slideInVertically(Motion.fast()) { it / 3 },
        exit = fadeOut(Motion.fast()) + slideOutVertically(Motion.fast()) { it / 3 },
        modifier = modifier,
    ) {
        // Keep showing the last message while it animates out.
        var last by remember { mutableStateOf(data) }
        if (data != null) last = data
        last?.let { Toast(it) }
    }
}

@Composable
private fun Toast(data: ToastData) {
    val colors = PmsTheme.colors
    val background = if (colors.isDark) colors.elevated2 else Color(0xFF252528)
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Row(
            Modifier
                .padding(Space.L)
                .widthIn(max = 560.dp)
                .elevation(8.dp, PmsTheme.shapes.medium)
                .background(background, PmsTheme.shapes.medium)
                .border(1.dp, if (colors.isDark) colors.border else Color.Transparent, PmsTheme.shapes.medium)
                .padding(start = Space.L, end = Space.XS, top = Space.XS, bottom = Space.XS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(data.text, Modifier.weight(1f, fill = false).padding(vertical = Space.S), style = PmsTheme.type.bodySmall)
            Spacer(Modifier.width(Space.S))
            if (data.actionLabel != null) {
                Box(
                    Modifier
                        .minimumTouchTarget()
                        .clickable(role = Role.Button, onClick = data::performAction)
                        .padding(horizontal = Space.M, vertical = Space.S)
                        .gradientContent(),
                ) { Text(data.actionLabel, style = PmsTheme.type.label) }
            }
            IconButton(onClick = data::dismiss) {
                Icon(PmsIcons.Close, stringResource(Res.string.action_close), Modifier.size(20.dp))
            }
        }
    }
}
