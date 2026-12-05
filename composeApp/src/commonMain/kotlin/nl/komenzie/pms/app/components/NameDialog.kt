package nl.komenzie.pms.app.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.overlay.AlertDialog
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.name
import org.jetbrains.compose.resources.stringResource

/** A dialog asking for one name. */
@Composable
fun NameDialog(
    title: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun submit() {
        if (name.isNotBlank()) {
            onDismiss()
            onConfirm(name.trim())
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.name)) },
                singleLine = true,
                keyboardActions =
                    androidx.compose.foundation.text
                        .KeyboardActions(onDone = { submit() }),
                modifier = Modifier.focusRequester(focus).onEnter(::submit),
            )
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = name.isNotBlank(),
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
