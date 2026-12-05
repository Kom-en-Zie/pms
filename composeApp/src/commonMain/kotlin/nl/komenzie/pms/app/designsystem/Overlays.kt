package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_close
import org.jetbrains.compose.resources.stringResource
import kotlin.coroutines.resume

/**
 * Tractie's dialog: 12 dp corners, 24 dp padding, a bold title, the actions at the bottom right
 * (main action last). Closes with Escape or a click outside.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    val colors = PmsTheme.colors
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(shown, enter = fadeIn(Motion.fast()) + scaleIn(Motion.fast(), initialScale = 0.96f)) {
            Column(
                modifier
                    .padding(Space.L)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .elevation(8.dp, PmsTheme.shapes.large)
                    .background(colors.elevated2, PmsTheme.shapes.large)
                    .padding(Space.XL),
            ) {
                if (title != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.contentEmphasis) {
                        ProvideTextStyle(PmsTheme.type.heading) { title() }
                    }
                    Spacer(Modifier.height(Space.M))
                }
                if (text != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.content) {
                        ProvideTextStyle(PmsTheme.type.body) {
                            Box(Modifier.weight(1f, fill = false)) { text() }
                        }
                    }
                }
                Spacer(Modifier.height(Space.XL))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.S, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/** Asks before something that can't be undone; the confirm button is red when [destructive]. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                destructive = destructive,
            ) { Text(confirmLabel) }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/**
 * A menu below (or, without room, above) the element it belongs to: Tractie's popover with
 * 6 dp corners, a thin border and `shadow.elevated-2`.
 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val colors = PmsTheme.colors
    val gap = with(LocalDensity.current) { Space.XS.roundToPx() }
    val provider = remember(gap) { MenuPositionProvider(gap) }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = properties) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(shown, enter = fadeIn(Motion.fast()) + scaleIn(Motion.fast(), initialScale = 0.97f)) {
            CompositionLocalProvider(LocalContentColor provides colors.content) {
                Column(
                    modifier
                        .padding(Space.XS)
                        .elevation(8.dp, PmsTheme.shapes.medium)
                        .background(colors.elevated2, PmsTheme.shapes.medium)
                        .border(1.dp, colors.borderSubtle, PmsTheme.shapes.medium)
                        .width(IntrinsicSize.Max)
                        .widthIn(min = 200.dp, max = 360.dp)
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Space.XS),
                    content = content,
                )
            }
        }
    }
}

/** A row in a [DropdownMenu]: 40 dp high, an optional icon before and after the text. */
@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides if (enabled) colors.content else colors.placeholder) {
        Row(
            modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 40.dp)
                .padding(horizontal = Space.M),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(LocalContentColor provides if (enabled) colors.contentSubtle else colors.placeholder) {
                    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { leadingIcon() }
                }
            }
            Box(Modifier.weight(1f)) { ProvideTextStyle(PmsTheme.type.body) { text() } }
            if (trailingIcon != null) trailingIcon()
        }
    }
}

private class MenuPositionProvider(
    private val gap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.left
        if (x + popupContentSize.width > windowSize.width) x = anchorBounds.right - popupContentSize.width
        x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        var y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height) y = anchorBounds.top - popupContentSize.height - gap
        y = y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}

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
