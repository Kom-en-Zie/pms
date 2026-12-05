package nl.komenzie.pms.app.richtext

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
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import kotlin.uuid.Uuid

private const val UUID = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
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

/** Marks an @-mention's text with the id of the person (see [MentionText][nl.komenzie.pms.app.richtext.mention.MentionText]). */
internal const val MENTION_ANNOTATION = "mention"

/**
 * Inline formatting, links, files and @-mentions. With [onMention], a mention is a link to that
 * person; every mention is marked with [MENTION_ANNOTATION].
 */
fun AsciiDoc.inline(
    text: String,
    linkColor: Color,
    mentionColor: Color,
    onAttachment: (Uuid) -> Unit,
    onMention: ((Uuid) -> Unit)? = null,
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
                    val label = "@" + g[4].replace("\\]", "]")
                    val id = Uuid.parse(g[3])
                    withAnnotation(MENTION_ANNOTATION, id.toString()) {
                        if (onMention == null) {
                            withStyle(mentionStyle) { append(label) }
                        } else {
                            val styles =
                                TextLinkStyles(mentionStyle, hoveredStyle = SpanStyle(background = mentionColor.copy(alpha = 0.18f)))
                            withLink(LinkAnnotation.Clickable(MENTION_ANNOTATION, styles) { onMention(id) }) { append(label) }
                        }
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
