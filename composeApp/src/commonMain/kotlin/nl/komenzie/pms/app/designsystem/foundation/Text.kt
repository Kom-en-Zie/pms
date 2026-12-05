package nl.komenzie.pms.app.designsystem.foundation

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.LocalTextStyle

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
