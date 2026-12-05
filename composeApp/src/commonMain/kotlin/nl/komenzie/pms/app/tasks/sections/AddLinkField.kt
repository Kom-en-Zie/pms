package nl.komenzie.pms.app.tasks.sections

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
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_link_add
import org.jetbrains.compose.resources.stringResource

/** Adds a link on Enter; "example.com" becomes "https://example.com". */
@Composable
internal fun AddLinkField(onAdd: (url: String) -> Unit) {
    var url by remember { mutableStateOf("") }
    OutlinedTextField(
        value = url,
        onValueChange = { url = it.trim() },
        singleLine = true,
        leadingIcon = { Icon(PmsIcons.Link, null) },
        placeholder = { Text(stringResource(Res.string.task_link_add)) },
        modifier =
            Modifier.fillMaxWidth().onEnter {
                if (url.isNotBlank()) {
                    onAdd(if (url.startsWith("http")) url else "https://$url")
                    url = ""
                }
            },
    )
}
