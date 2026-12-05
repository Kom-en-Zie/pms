package nl.komenzie.pms.app.tasks.header

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.type
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.foundation.onEscape
import nl.komenzie.pms.app.designsystem.input.InlineTextField
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/** The title as a borderless field: edit in place, Enter saves, Escape restores. */
@Composable
internal fun TitleField(
    title: String,
    canEdit: Boolean,
    onRename: (String) -> Unit,
) {
    var text by remember(title) { mutableStateOf(title) }
    var focused by remember { mutableStateOf(false) }
    InlineTextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        enabled = canEdit,
        textStyle = PmsTheme.type.title,
        // Shifted left by the field's own padding, so the text lines up with the content below.
        modifier =
            Modifier
                .offset(x = -Space.S)
                .widthIn(max = ReadableWidth)
                .fillMaxWidth()
                .onFocusChanged {
                    if (focused && !it.isFocused) onRename(text.trim())
                    focused = it.isFocused
                }.onEnter { onRename(text.trim()) }
                .onEscape { text = title },
    )
}
