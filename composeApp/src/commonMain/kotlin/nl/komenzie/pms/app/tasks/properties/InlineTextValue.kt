package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.property_empty
import org.jetbrains.compose.resources.stringResource

/** A value shown as text and edited in place; saves on Enter or when leaving the field. */
@Composable
internal fun InlineTextValue(
    value: String,
    canEdit: Boolean,
    modifier: Modifier = Modifier,
    onSave: (String) -> Unit,
) {
    var text by remember(value) { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        enabled = canEdit,
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.property_empty)) },
        textStyle = PmsTheme.type.body,
        modifier =
            modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (focused && !it.isFocused && text != value) onSave(text.trim())
                    focused = it.isFocused
                }.onEnter { if (text != value) onSave(text.trim()) },
    )
}
