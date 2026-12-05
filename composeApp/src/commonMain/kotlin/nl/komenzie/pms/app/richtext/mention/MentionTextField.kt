package nl.komenzie.pms.app.richtext.mention

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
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
