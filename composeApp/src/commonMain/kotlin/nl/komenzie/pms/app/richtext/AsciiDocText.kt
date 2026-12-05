package nl.komenzie.pms.app.richtext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.AttachmentImage
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.richtext.mention.MentionText
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import kotlin.uuid.Uuid

/** Renders AsciiDoc text. Images that are attachments are shown inline; files open on click. */
@Composable
fun AsciiDocText(
    text: String,
    onOpenAttachment: (Uuid) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(text) { AsciiDoc.parse(text) }
    val link = PmsTheme.colors.contentEmphasis
    val mention = PmsTheme.colors.contentEmphasis
    val navigator = LocalGraph.current.navigator

    fun inline(text: String) = AsciiDoc.inline(text, link, mention, onOpenAttachment, onMention = { navigator.push(Route.Person(it)) })
    SelectionContainer(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (block in blocks) {
                when (block) {
                    is AsciiBlock.Paragraph -> {
                        MentionText(inline(block.text), style = PmsTheme.type.body)
                    }

                    is AsciiBlock.Heading -> {
                        MentionText(
                            inline(block.text),
                            style = if (block.level <= 2) PmsTheme.type.subheading else PmsTheme.type.label,
                        )
                    }

                    is AsciiBlock.Item -> {
                        Row(Modifier.padding(start = 16.dp * (block.depth - 1))) {
                            Text(
                                if (block.ordered) "–" else "•",
                                modifier = Modifier.padding(end = 8.dp),
                                color = PmsTheme.colors.contentSubtle,
                            )
                            MentionText(inline(block.text), style = PmsTheme.type.body)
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
                            Text(block.alt.ifEmpty { block.target }, style = PmsTheme.type.body)
                        }
                    }

                    is AsciiBlock.Code -> {
                        Surface(color = PmsTheme.colors.emphasisSecondary, shape = PmsTheme.shapes.small) {
                            Box(Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(block.text, fontFamily = FontFamily.Monospace, style = PmsTheme.type.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
