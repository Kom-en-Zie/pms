package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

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
