package nl.komenzie.pms.app.richtext.mention

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import nl.komenzie.pms.shared.comment.MentionEdits
import nl.komenzie.pms.shared.comment.Mentions
import nl.komenzie.pms.shared.user.UserDto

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

/**
 * [next], the field's result of an edit to [previous], with every mention kept whole (see
 * [MentionEdits]): Backspace after "@Anna" removes the whole mention. Edits it leaves alone keep
 * their state, such as text still being composed.
 */
fun keepMentionsWhole(
    previous: TextFieldValue,
    next: TextFieldValue,
): TextFieldValue {
    val after = MentionEdits.State(next.text, next.selection.start, next.selection.end)
    val kept = MentionEdits.keepWhole(MentionEdits.State(previous.text, previous.selection.start, previous.selection.end), after)
    return if (kept == after) next else TextFieldValue(kept.text, TextRange(kept.start, kept.end))
}
