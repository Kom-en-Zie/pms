package nl.komenzie.pms.app.richtext.mention

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle

/** Shows `mention:<id>[Name]` as a highlighted "@Name" while keeping the macro in the text. */
internal class MentionTransformation(
    private val color: Color,
) : VisualTransformation {
    private val macro = Regex("""mention:[0-9a-fA-F-]{36}\[((?:\\]|[^\]])*)]""")

    override fun filter(text: AnnotatedString): TransformedText {
        val matches = macro.findAll(text.text).toList()
        if (matches.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        // Segments: (original range, transformed range).
        val segments = ArrayList<Pair<IntRange, IntRange>>()
        val out =
            buildAnnotatedString {
                var last = 0
                for (m in matches) {
                    append(text.text.substring(last, m.range.first))
                    val start = length
                    withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold, background = color.copy(alpha = 0.10f))) {
                        append("@" + m.groupValues[1].replace("\\]", "]"))
                    }
                    segments += m.range to (start until length)
                    last = m.range.last + 1
                }
                append(text.text.substring(last))
            }
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int {
                    var shift = 0
                    for ((orig, trans) in segments) {
                        if (offset <= orig.first) break
                        if (offset <= orig.last) return trans.last + 1
                        shift += (trans.last - trans.first) - (orig.last - orig.first)
                    }
                    return (offset + shift).coerceIn(0, out.length)
                }

                override fun transformedToOriginal(offset: Int): Int {
                    var shift = 0
                    for ((orig, trans) in segments) {
                        if (offset <= trans.first) break
                        if (offset <= trans.last) return orig.last + 1
                        shift += (orig.last - orig.first) - (trans.last - trans.first)
                    }
                    return (offset + shift).coerceIn(0, text.length)
                }
            }
        return TransformedText(out, mapping)
    }
}
