package nl.komenzie.pms.app.richtext

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEscape
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_save
import nl.komenzie.pms.app.resources.task_description_hint
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** An AsciiDoc text that is read until clicked, then edited; Ctrl+Enter saves, Escape cancels. */
@Composable
fun EditableRichText(
    text: String,
    placeholder: String,
    canEdit: Boolean,
    onSave: (String) -> Unit,
    onOpenAttachment: (Uuid) -> Unit,
    uploadForText: (suspend () -> String?)? = null,
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(editing) { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    Box(Modifier.widthIn(max = ReadableWidth).fillMaxWidth().animateContentSize(Motion.fast())) {
        if (editing) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            Column {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 4,
                    supportingText = { Text(stringResource(Res.string.task_description_hint)) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onEscape { editing = false }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown && event.key == Key.Enter &&
                                    (event.isCtrlPressed || event.isMetaPressed)
                                ) {
                                    editing = false
                                    onSave(draft.text)
                                    true
                                } else {
                                    false
                                }
                            },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (uploadForText != null) {
                        IconButton(onClick = {
                            scope.launch {
                                uploadForText()?.let { snippet ->
                                    val at = draft.selection.start
                                    draft =
                                        TextFieldValue(
                                            draft.text.substring(0, at) + snippet + draft.text.substring(at),
                                            TextRange(at + snippet.length),
                                        )
                                }
                            }
                        }) { Icon(PmsIcons.Attach, null) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { editing = false }) { Text(stringResource(Res.string.action_cancel)) }
                    TextButton(onClick = {
                        editing = false
                        onSave(draft.text)
                    }) { Text(stringResource(Res.string.action_save)) }
                }
            }
        } else {
            Surface(
                onClick = { if (canEdit) editing = true },
                enabled = canEdit,
                color = Color.Transparent,
                shape = PmsTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                    if (text.isBlank()) {
                        Text(placeholder, style = PmsTheme.type.body, color = PmsTheme.colors.contentSubtle)
                    } else {
                        AsciiDocText(text, onOpenAttachment)
                    }
                }
            }
        }
    }
}
