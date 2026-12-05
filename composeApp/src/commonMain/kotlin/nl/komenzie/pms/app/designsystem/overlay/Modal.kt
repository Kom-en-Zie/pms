package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * A dialog to look at something rather than answer a question: Tractie's 12 dp corners, with a
 * cross at the top right. Escape and a click outside close it too; give it a route of its own so
 * the back button does as well. The content scrolls when it is taller than the window, below the
 * cross.
 */
@Composable
fun Modal(
    onDismissRequest: () -> Unit,
    closeLabel: String,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 480.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PmsTheme.colors
    Dialog(onDismissRequest, DialogProperties(usePlatformDefaultWidth = false)) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(shown, enter = fadeIn(Motion.fast()) + scaleIn(Motion.fast(), initialScale = 0.96f)) {
            CompositionLocalProvider(LocalContentColor provides colors.content) {
                Box(
                    modifier
                        .padding(Space.L)
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .elevation(8.dp, PmsTheme.shapes.large)
                        .background(colors.elevated2, PmsTheme.shapes.large),
                ) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(Space.XL), content = content)
                    IconButton(onDismissRequest, Modifier.align(Alignment.TopEnd).padding(Space.XS)) {
                        Icon(PmsIcons.Close, closeLabel)
                    }
                }
            }
        }
    }
}
