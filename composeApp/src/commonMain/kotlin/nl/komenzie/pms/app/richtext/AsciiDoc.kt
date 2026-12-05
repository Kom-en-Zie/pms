package nl.komenzie.pms.app.richtext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.AttachmentImage
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import kotlin.uuid.Uuid

/** The part of AsciiDoc PMS renders. Unknown syntax is shown as plain text. */
sealed interface AsciiBlock {
    data class Paragraph(
        val text: String,
    ) : AsciiBlock

    data class Heading(
        val level: Int,
        val text: String,
    ) : AsciiBlock

    data class Item(
        val depth: Int,
        val ordered: Boolean,
        val text: String,
    ) : AsciiBlock

    data class Image(
        val target: String,
        val alt: String,
    ) : AsciiBlock

    data class Code(
        val text: String,
    ) : AsciiBlock
}

object AsciiDoc {
    private val IMAGE = Regex("""^image::(\S+?)\[(.*)]\s*$""")
    private val HEADING = Regex("""^(={1,5})\s+(.*)$""")
    private val BULLET = Regex("""^(\*{1,5}|-)\s+(.*)$""")
    private val NUMBERED = Regex("""^(\.{1,5})\s+(.*)$""")

    /**
     * Splits text into blocks. Unlike strict AsciiDoc, single line breaks are kept: people type
     * comments like chat messages.
     */
    fun parse(source: String): List<AsciiBlock> {
        val blocks = ArrayList<AsciiBlock>()
        val paragraph = ArrayList<String>()
        val code = ArrayList<String>()
        var inCode = false

        fun flush() {
            if (paragraph.isNotEmpty()) blocks += AsciiBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
        for (line in source.replace("\r\n", "\n").lines()) {
            if (line.trim() == "----") {
                if (inCode) blocks += AsciiBlock.Code(code.joinToString("\n")) else flush()
                code.clear()
                inCode = !inCode
                continue
            }
            if (inCode) {
                code += line
                continue
            }
            val image = IMAGE.find(line)
            val heading = HEADING.find(line)
            val bullet = BULLET.find(line)
            val numbered = NUMBERED.find(line)
            when {
                line.isBlank() -> {
                    flush()
                }

                image != null -> {
                    flush()
                    blocks += AsciiBlock.Image(image.groupValues[1], image.groupValues[2])
                }

                heading != null -> {
                    flush()
                    blocks += AsciiBlock.Heading(heading.groupValues[1].length, heading.groupValues[2])
                }

                bullet != null -> {
                    flush()
                    blocks +=
                        AsciiBlock.Item(if (bullet.groupValues[1] == "-") 1 else bullet.groupValues[1].length, false, bullet.groupValues[2])
                }

                numbered != null -> {
                    flush()
                    blocks += AsciiBlock.Item(numbered.groupValues[1].length, true, numbered.groupValues[2])
                }

                else -> {
                    paragraph += line.removeSuffix(" +")
                }
            }
        }
        if (inCode) blocks += AsciiBlock.Code(code.joinToString("\n"))
        flush()
        return blocks
    }

    private val UUID = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    private val INLINE =
        Regex(
            listOf(
                """link:(\S+?)\[([^\]]*)]""",
                """mention:($UUID)\[((?:\\]|[^\]])*)]""",
                """attachment:($UUID)\[([^\]]*)]""",
                """(https?://[^\s\[\]<>]+)""",
                """\*([^*\n]+)\*""",
                """(^|[\s(])_([^_\n]+)_""",
                """`([^`\n]+)`""",
            ).joinToString("|"),
        )

    /** Inline formatting, links, files and @-mentions. */
    fun inline(
        text: String,
        linkColor: Color,
        mentionColor: Color,
        onAttachment: (Uuid) -> Unit,
    ): AnnotatedString =
        buildAnnotatedString {
            val linkStyles = TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
            var last = 0
            for (match in INLINE.findAll(text)) {
                append(text.substring(last, match.range.first))
                val g = match.groupValues
                when {
                    g[1].isNotEmpty() -> {
                        val target = g[1]
                        val label = g[2].ifEmpty { target }
                        val attachment =
                            target
                                .removePrefix(AttachmentReferences.SCHEME)
                                .takeIf {
                                    target.startsWith(AttachmentReferences.SCHEME)
                                }?.let { Uuid.parseOrNull(it) }
                        when {
                            attachment != null -> {
                                withLink(
                                    LinkAnnotation.Clickable("attachment", linkStyles) { onAttachment(attachment) },
                                ) { append(label) }
                            }

                            target.startsWith(
                                "http://",
                            ) || target.startsWith("https://") -> {
                                withLink(LinkAnnotation.Url(target, linkStyles)) { append(label) }
                            }

                            else -> {
                                append(label)
                            }
                        }
                    }

                    g[3].isNotEmpty() -> {
                        val mentionStyle =
                            SpanStyle(color = mentionColor, fontWeight = FontWeight.SemiBold, background = mentionColor.copy(alpha = 0.10f))
                        withStyle(mentionStyle) {
                            append("@" + g[4].replace("\\]", "]"))
                        }
                    }

                    g[5].isNotEmpty() -> {
                        val id = Uuid.parse(g[5])
                        withLink(
                            LinkAnnotation.Clickable("attachment", linkStyles) { onAttachment(id) },
                        ) { append(g[6].ifEmpty { "bestand" }) }
                    }

                    g[7].isNotEmpty() -> {
                        withLink(LinkAnnotation.Url(g[7], linkStyles)) { append(g[7]) }
                    }

                    g[8].isNotEmpty() -> {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(g[8]) }
                    }

                    g[10].isNotEmpty() -> {
                        append(g[9])
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(g[10]) }
                    }

                    g[11].isNotEmpty() -> {
                        withStyle(
                            SpanStyle(fontFamily = FontFamily.Monospace, background = mentionColor.copy(alpha = 0.10f)),
                        ) { append(g[11]) }
                    }

                    else -> {
                        append(match.value)
                    }
                }
                last = match.range.last + 1
            }
            append(text.substring(last))
        }
}

/** Renders AsciiDoc text. Images that are attachments are shown inline; files open on click. */
@Composable
fun AsciiDocText(
    text: String,
    onOpenAttachment: (Uuid) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(text) { AsciiDoc.parse(text) }
    val link = MaterialTheme.colorScheme.primary
    val mention = MaterialTheme.colorScheme.tertiary
    SelectionContainer(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (block in blocks) {
                when (block) {
                    is AsciiBlock.Paragraph -> {
                        Text(AsciiDoc.inline(block.text, link, mention, onOpenAttachment), style = MaterialTheme.typography.bodyMedium)
                    }

                    is AsciiBlock.Heading -> {
                        Text(
                            AsciiDoc.inline(block.text, link, mention, onOpenAttachment),
                            style = if (block.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                        )
                    }

                    is AsciiBlock.Item -> {
                        Row(Modifier.padding(start = 16.dp * (block.depth - 1))) {
                            Text(
                                if (block.ordered) "–" else "•",
                                modifier = Modifier.padding(end = 8.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(AsciiDoc.inline(block.text, link, mention, onOpenAttachment), style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is AsciiBlock.Image -> {
                        val id =
                            block.target
                                .takeIf {
                                    it.startsWith(AttachmentReferences.SCHEME)
                                }?.let { Uuid.parseOrNull(it.removePrefix(AttachmentReferences.SCHEME)) }
                        if (id != null) {
                            AttachmentImage(id, block.alt, onClick = { onOpenAttachment(id) })
                        } else {
                            Text(block.alt.ifEmpty { block.target }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    is AsciiBlock.Code -> {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.small) {
                            Box(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(block.text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
