package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEscape
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_close
import org.jetbrains.compose.resources.stringResource

/**
 * Tractie's side panel: a titled panel at the side of the screen, with actions and a close
 * button in its header. Escape closes it.
 */
@Composable
fun SidePanel(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    // The panel sets its own content colour: it may be opened from the black navigation bar.
    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Column(
            modifier
                .background(colors.elevated1)
                .onEscape(onClose)
                .focusRequester(focus)
                .focusable(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .drawBehind { drawRect(colors.borderSubtle, Offset(0f, size.height - 1.dp.toPx())) }
                    .padding(start = Space.L, end = Space.XS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = PmsTheme.type.heading, color = colors.contentEmphasis, modifier = Modifier.weight(1f), maxLines = 1)
                actions()
                IconButton(onClick = onClose) { Icon(PmsIcons.Close, stringResource(Res.string.action_close)) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}
