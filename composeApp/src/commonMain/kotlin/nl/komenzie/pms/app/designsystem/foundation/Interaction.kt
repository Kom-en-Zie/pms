package nl.komenzie.pms.app.designsystem.foundation

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor

/** Reserves at least [size] around small controls so they are easy to tap (48 dp, docs/ux-guidelines.md). */
fun Modifier.minimumTouchTarget(size: Dp = 48.dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val min = size.roundToPx()
        val width = maxOf(placeable.width, min.coerceAtMost(constraints.maxWidth))
        val height = maxOf(placeable.height, min.coerceAtMost(constraints.maxHeight))
        layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
    }

/**
 * Tractie's interaction states for everything clickable: a light tint of the content colour on
 * hover and a stronger one while pressed, and a 2 dp focus ring for keyboard users. Clip the
 * clickable to its shape first so the tint follows the corners.
 */
object StateLayerIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = StateLayerNode(interactionSource)

    override fun hashCode(): Int = -1

    override fun equals(other: Any?) = other === this
}

private class StateLayerNode(
    private val interactions: InteractionSource,
) : Modifier.Node(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var hovered = 0
    private var pressed = 0
    private var focused = 0

    override fun onAttach() {
        coroutineScope.launch {
            interactions.interactions.collect { interaction ->
                when (interaction) {
                    is HoverInteraction.Enter -> hovered++
                    is HoverInteraction.Exit -> hovered = (hovered - 1).coerceAtLeast(0)
                    is PressInteraction.Press -> pressed++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed = (pressed - 1).coerceAtLeast(0)
                    is FocusInteraction.Focus -> focused++
                    is FocusInteraction.Unfocus -> focused = (focused - 1).coerceAtLeast(0)
                }
                invalidateDraw()
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val tint = currentValueOf(LocalContentColor)
        val alpha =
            when {
                pressed > 0 -> 0.12f
                hovered > 0 -> 0.06f
                else -> 0f
            }
        if (alpha > 0f) drawRect(tint.copy(alpha = alpha))
        if (focused > 0) {
            val width = 2.dp.toPx()
            drawRect(
                currentValueOf(LocalFocusRingColor),
                topLeft = Offset(width / 2, width / 2),
                size = Size(size.width - width, size.height - width),
                style = Stroke(width),
            )
        }
    }
}

/** The colour of the keyboard focus ring; set by the theme. */
val LocalFocusRingColor = staticCompositionLocalOf { Color.Black }
