package nl.komenzie.pms.app.richtext

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.DropdownMenu
import nl.komenzie.pms.app.designsystem.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.OutlinedTextField
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.shared.comment.Mentions
import nl.komenzie.pms.shared.user.UserDto

/**
 * A text field for comments: typing `@` suggests people who can see the task; picking one inserts a
 * mention macro, which the field shows as "@Name". Ctrl/Cmd+Enter submits.
 */
@Composable
fun MentionTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    mentionable: List<UserDto>,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val query = mentionQuery(value)
    val suggestions =
        remember(query, mentionable) {
            query?.let { (_, text) -> mentionable.filter { it.displayName.contains(text, ignoreCase = true) }.take(6) }.orEmpty()
        }
    val mentionColor = PmsTheme.colors.contentEmphasis
    val transformation = remember(mentionColor) { MentionTransformation(mentionColor) }
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            visualTransformation = transformation,
            minLines = 2,
            maxLines = 8,
            trailingIcon = trailingIcon,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { event ->
                        if (onSubmit != null && event.type == KeyEventType.KeyDown && event.key == Key.Enter &&
                            (event.isCtrlPressed || event.isMetaPressed)
                        ) {
                            onSubmit()
                            true
                        } else {
                            false
                        }
                    },
        )
        DropdownMenu(
            expanded = suggestions.isNotEmpty(),
            onDismissRequest = {},
            properties = PopupProperties(focusable = false),
        ) {
            suggestions.forEach { user ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(user.displayName, 24.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(user.displayName)
                        }
                    },
                    onClick = { onValueChange(insertMention(value, query!!.first, user)) },
                )
            }
        }
    }
}

/** The `@query` right before the cursor: its start index and text, if the user is typing one. */
fun mentionQuery(value: TextFieldValue): Pair<Int, String>? {
    val cursor = value.selection.start
    if (cursor != value.selection.end || cursor > value.text.length) return null
    val before = value.text.substring(0, cursor)
    val at = before.lastIndexOf('@')
    if (at < 0 || (at > 0 && !before[at - 1].isWhitespace())) return null
    val text = before.substring(at + 1)
    if (text.length > 30 || text.contains('\n') || text.contains("  ")) return null
    return at to text
}

fun insertMention(
    value: TextFieldValue,
    start: Int,
    user: UserDto,
): TextFieldValue {
    val macro = Mentions.macro(user.id, user.displayName) + " "
    val text = value.text.substring(0, start) + macro + value.text.substring(value.selection.start)
    return TextFieldValue(text, TextRange(start + macro.length))
}

/** Shows `mention:<id>[Name]` as a highlighted "@Name" while keeping the macro in the text. */
private class MentionTransformation(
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
