package nl.komenzie.pms.app.richtext.mention

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntRect
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.overlay.HoverCard
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.people.PersonCard
import nl.komenzie.pms.app.richtext.MENTION_ANNOTATION
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

/**
 * Text with @-mentions. Resting the mouse on a name shows that person's card attached to it; a
 * click on the name or the card opens their profile. Touch has no hover: a tap opens the profile.
 */
@Composable
internal fun MentionText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val mentions = remember(text) { text.getStringAnnotations(MENTION_ANNOTATION, 0, text.length) }
    if (mentions.isEmpty()) {
        Text(text, modifier, style = style)
        return
    }
    val navigator = LocalGraph.current.navigator
    val scope = rememberCoroutineScope()
    val hover = remember { MentionHover(scope) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Box(modifier) {
        Text(
            text,
            style = style,
            onTextLayout = { layout = it },
            modifier =
                Modifier.pointerInput(mentions) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: continue
                            if (change.type != PointerType.Mouse) continue
                            when (event.type) {
                                PointerEventType.Exit -> hover.overText(null)

                                // Scrolling moves the text away from under the pointer.
                                PointerEventType.Scroll, PointerEventType.Press -> hover.dismiss()

                                else -> hover.overText(layout?.mentionAt(change.position, mentions))
                            }
                        }
                    }
                },
        )
        hover.shown?.let { shown ->
            HoverCard(
                shown.box,
                onDismissRequest = hover::dismiss,
                modifier =
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                when (awaitPointerEvent().type) {
                                    PointerEventType.Enter -> hover.overCard(true)
                                    PointerEventType.Exit -> hover.overCard(false)
                                    else -> Unit
                                }
                            }
                        }
                    },
            ) {
                // The card is not part of the text around it.
                DisableSelection {
                    PersonCard(shown.userId, onOpen = {
                        hover.dismiss()
                        navigator.push(Route.Person(shown.userId))
                    })
                }
            }
        }
    }
}

/** The mention whose text is under [position], with its box on that line (a name can wrap). */
private fun TextLayoutResult.mentionAt(
    position: Offset,
    mentions: List<AnnotatedString.Range<String>>,
): HoveredMention? {
    val line = getLineForVerticalPosition(position.y)
    val lineStart = getLineStart(line)
    val lineEnd = getLineEnd(line)
    for (mention in mentions) {
        val start = maxOf(mention.start, lineStart)
        val end = minOf(mention.end, lineEnd)
        if (start >= end) continue
        val first = getBoundingBox(start)
        val last = getBoundingBox(end - 1)
        val left = minOf(first.left, last.left)
        val right = maxOf(first.right, last.right)
        if (position.x in left..right && position.y in first.top..first.bottom) {
            val box = IntRect(left.roundToInt(), first.top.roundToInt(), right.roundToInt(), first.bottom.roundToInt())
            return Uuid.parseOrNull(mention.item)?.let { HoveredMention(it, box) }
        }
    }
    return null
}
