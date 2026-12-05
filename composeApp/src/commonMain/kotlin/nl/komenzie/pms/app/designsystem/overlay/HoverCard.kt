package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * Tractie's popover attached to a piece of text, such as a name: just below it (or, without room,
 * just above), lined up with where it starts. [anchor] is that text's box within the parent
 * layout. It doesn't take focus, so what is underneath keeps working.
 */
@Composable
fun HoverCard(
    anchor: IntRect,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PmsTheme.colors
    val density = LocalDensity.current
    val provider =
        remember(anchor, density) {
            with(
                density,
            ) { AnchorPositionProvider(anchor, gap = Space.XS.roundToPx(), margin = Space.XS.roundToPx(), edge = Space.S.roundToPx()) }
        }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = false)) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            shown,
            enter = fadeIn(Motion.fast()) + scaleIn(Motion.fast(), initialScale = 0.97f, transformOrigin = TransformOrigin(0f, 0f)),
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.content) {
                Column(
                    modifier
                        // Room for the shadow; it also bridges the gap to the text, for the pointer on its way over.
                        .padding(Space.XS)
                        .elevation(8.dp, PmsTheme.shapes.medium)
                        .background(colors.elevated2, PmsTheme.shapes.medium)
                        .border(1.dp, colors.borderSubtle, PmsTheme.shapes.medium),
                    content = content,
                )
            }
        }
    }
}

/**
 * Below [anchor] with a small [gap], or above it without room, and at least [edge] from the sides
 * of the window. [margin] is the transparent edge around the card.
 */
private class AnchorPositionProvider(
    private val anchor: IntRect,
    private val gap: Int,
    private val margin: Int,
    private val edge: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val target = anchor.translate(anchorBounds.topLeft)
        val inset = edge - margin
        val x = (target.left - margin).coerceIn(inset, maxOf(inset, windowSize.width - popupContentSize.width - inset))
        var y = target.bottom + gap - margin
        if (y + popupContentSize.height > windowSize.height) y = target.top - gap + margin - popupContentSize.height
        return IntOffset(x, y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)))
    }
}
