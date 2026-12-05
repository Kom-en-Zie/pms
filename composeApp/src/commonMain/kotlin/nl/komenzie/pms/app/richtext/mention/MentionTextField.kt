package nl.komenzie.pms.app.richtext.mention

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.comment.MentionEdits
import nl.komenzie.pms.shared.user.UserDto

/**
 * A text field for comments: typing `@` suggests people who can see the task; picking one inserts a
 * mention macro, which the field shows as "@Name" and edits as one character. The first suggestion
 * is highlighted: Tab, Shift+Tab and the arrow keys move the highlight, Enter picks it and Escape
 * closes the suggestions. Ctrl/Cmd+Enter submits.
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
    // Escape closes the suggestions for this `@` until another one is typed.
    var dismissedAt by remember { mutableStateOf<Int?>(null) }
    if (query == null && dismissedAt != null) SideEffect { dismissedAt = null }
    val suggestions =
        remember(query, mentionable, dismissedAt) {
            query
                ?.takeIf { it.first != dismissedAt }
                ?.let { (_, text) -> mentionable.filter { it.displayName.contains(text, ignoreCase = true) }.take(6) }
                .orEmpty()
        }
    var highlighted by remember(query) { mutableIntStateOf(0) }
    val active = highlighted.coerceIn(0, (suggestions.size - 1).coerceAtLeast(0))

    fun pick(user: UserDto) {
        query?.let { onValueChange(insertMention(value, it.first, user)) }
    }

    fun move(step: Int) {
        highlighted = (active + step).mod(suggestions.size)
    }
    val mentionColor = PmsTheme.colors.contentEmphasis
    val transformation = remember(mentionColor) { MentionTransformation(mentionColor) }
    // Before the caller's modifier, so with suggestions open Escape closes them rather than, say, an edit.
    val suggestionKeys =
        Modifier.onPreviewKeyEvent { event ->
            if (suggestions.isEmpty() || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            when (event.key) {
                Key.DirectionDown -> move(1)
                Key.DirectionUp -> move(-1)
                Key.Tab -> move(if (event.isShiftPressed) -1 else 1)
                Key.Enter, Key.NumPadEnter -> pick(suggestions[active])
                Key.Escape -> dismissedAt = query?.first
                else -> return@onPreviewKeyEvent false
            }
            true
        }
    // Word keys (Option on macOS, Ctrl elsewhere) are handled here, with a mention as one word: the
    // field's own handling works on the "@Name" shown and gets lost (or fails) on the macro behind it.
    val wordKeys =
        Modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || !(event.isAltPressed || event.isCtrlPressed) || event.isMetaPressed) {
                return@onPreviewKeyEvent false
            }
            val state = MentionEdits.State(value.text, value.selection.start, value.selection.end)
            val result =
                when (event.key) {
                    Key.Backspace -> MentionEdits.deleteWord(state, forward = false)
                    Key.Delete -> MentionEdits.deleteWord(state, forward = true)
                    Key.DirectionLeft -> MentionEdits.moveWord(state, forward = false, extend = event.isShiftPressed)
                    Key.DirectionRight -> MentionEdits.moveWord(state, forward = true, extend = event.isShiftPressed)
                    else -> return@onPreviewKeyEvent false
                }
            onValueChange(TextFieldValue(result.text, TextRange(result.start, result.end)))
            true
        }
    Box(suggestionKeys.then(wordKeys).then(modifier)) {
        OutlinedTextField(
            value = value,
            // A mention shows as "@Name" and edits as one character.
            onValueChange = { onValueChange(keepMentionsWhole(value, it)) },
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
            suggestions.forEachIndexed { index, user ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(user.displayName, 24.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(user.displayName)
                        }
                    },
                    onClick = { pick(user) },
                    selected = index == active,
                    // The mouse moves the highlight too, so only one row ever looks active.
                    modifier =
                        Modifier.pointerInput(index) {
                            awaitPointerEventScope {
                                while (true) {
                                    if (awaitPointerEvent().type == PointerEventType.Move) highlighted = index
                                }
                            }
                        },
                )
            }
        }
    }
}
