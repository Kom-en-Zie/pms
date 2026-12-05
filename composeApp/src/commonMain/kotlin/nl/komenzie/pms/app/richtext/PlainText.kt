package nl.komenzie.pms.app.richtext

import androidx.compose.ui.graphics.Color

/** AsciiDoc as one line of plain text, for previews: markup gone, mentions as "@Name", links as their label. */
fun AsciiDoc.plainText(source: String): String =
    parse(source)
        .joinToString(" ") { block ->
            when (block) {
                is AsciiBlock.Paragraph -> inline(block.text)
                is AsciiBlock.Heading -> inline(block.text)
                is AsciiBlock.Item -> inline(block.text)
                is AsciiBlock.Image -> block.alt
                is AsciiBlock.Code -> block.text
            }
        }.replace(Regex("\\s+"), " ")
        .trim()

private fun AsciiDoc.inline(text: String): String = inline(text, Color.Unspecified, Color.Unspecified, onAttachment = {}).text
