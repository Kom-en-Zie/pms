package nl.komenzie.pms.app.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.foundation.onEscape
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField

/** A field that adds an item on Enter and stays focused for the next one. */
@Composable
fun QuickAdd(
    placeholder: String,
    modifier: Modifier = Modifier,
    onAdd: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(PmsIcons.Add, null) },
        singleLine = true,
        modifier =
            modifier
                .fillMaxWidth()
                .onEscape { text = "" }
                .onEnter {
                    if (text.isNotBlank()) {
                        onAdd(text.trim())
                        text = ""
                    }
                },
    )
}
