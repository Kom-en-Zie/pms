package nl.komenzie.pms.app.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// The building blocks every component uses: text, icons, surfaces and Tractie's interaction
// states (a quiet hover and pressed tint, a clear focus ring) instead of ripples.

/** Text in the current [LocalTextStyle] and [LocalContentColor]. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    BasicText(
        text,
        modifier,
        mergeStyle(style, color, fontSize, fontStyle, fontWeight, fontFamily, textDecoration, textAlign),
        onTextLayout,
        overflow,
        softWrap,
        maxLines,
        minLines,
    )
}

/** Styled text, e.g. with links or mentions. */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    BasicText(
        text,
        modifier,
        mergeStyle(style, color, TextUnit.Unspecified, null, fontWeight, null, null, textAlign),
        onTextLayout,
        overflow,
        softWrap,
        maxLines,
        minLines,
        inlineContent,
    )
}

@Composable
private fun mergeStyle(
    style: TextStyle,
    color: Color,
    fontSize: TextUnit,
    fontStyle: FontStyle?,
    fontWeight: FontWeight?,
    fontFamily: FontFamily?,
    textDecoration: TextDecoration?,
    textAlign: TextAlign?,
): TextStyle {
    val resolved = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    return style.merge(
        TextStyle(
            color = resolved,
            fontSize = fontSize,
            fontStyle = fontStyle,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            textDecoration = textDecoration,
            textAlign = textAlign ?: TextAlign.Unspecified,
        ),
    )
}

/** Sets the text style for [content], on top of the current one. */
@Composable
fun ProvideTextStyle(
    value: TextStyle,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.merge(value), content = content)
}

/** A 24 dp outline icon (unless [modifier] sizes it) in the content colour. */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val painter = rememberVectorPainter(imageVector)
    val semantics =
        if (contentDescription != null) {
            Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        } else {
            Modifier
        }
    Box(
        modifier
            .then(semantics)
            .paint(painter, colorFilter = if (tint.isSpecified) ColorFilter.tint(tint) else null, contentScale = ContentScale.Fit),
    )
}

/**
 * A shape with a background and the content colour for what is on it. Like a Tractie container:
 * an optional border and shadow (`shadow.elevated-*`), and hover/pressed states when clickable.
 */
@Composable
fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = PmsTheme.colors.background,
    contentColor: Color = LocalContentColor.current,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(modifier.surface(shape, color, border, shadowElevation), propagateMinConstraints = true) { content() }
    }
}

@Composable
fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = PmsTheme.colors.background,
    contentColor: Color = LocalContentColor.current,
    border: BorderStroke? = null,
    shadowElevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier
                .surface(shape, color, border, shadowElevation)
                .clickable(enabled = enabled, onClick = onClick),
            propagateMinConstraints = true,
        ) { content() }
    }
}

private fun Modifier.surface(
    shape: Shape,
    color: Color,
    border: BorderStroke?,
    shadowElevation: Dp,
): Modifier =
    this
        .then(if (shadowElevation > 0.dp) Modifier.elevation(shadowElevation, shape) else Modifier)
        .then(if (border != null) Modifier.border(border, shape) else Modifier)
        .background(color, shape)
        .clip(shape)

/** A soft shadow like Tractie's `shadow.elevated-1` (2 dp) and `shadow.elevated-2` (8 dp). */
fun Modifier.elevation(
    elevation: Dp,
    shape: Shape,
): Modifier = shadow(elevation, shape, clip = false, ambientColor = Color(0x29000000), spotColor = Color(0x29000000))

/** Reserves at least [size] around small controls so they are easy to tap (48 dp, docs/ux-guidelines.md). */
fun Modifier.minimumTouchTarget(size: Dp = 48.dp): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val min = size.roundToPx()
        val width = maxOf(placeable.width, min.coerceAtMost(constraints.maxWidth))
        val height = maxOf(placeable.height, min.coerceAtMost(constraints.maxHeight))
        layout(width, height) { placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2) }
    }

@Composable
fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = PmsTheme.colors.border,
) {
    Box(modifier.fillMaxWidth().height(thickness).background(color))
}

@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = PmsTheme.colors.border,
) {
    Box(modifier.fillMaxHeight().width(thickness).background(color))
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
