package nl.komenzie.pms.app.manage.properties

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.input.Switch
import nl.komenzie.pms.app.designsystem.overlay.AlertDialog
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.property_all_lists
import nl.komenzie.pms.app.resources.property_new
import nl.komenzie.pms.app.resources.property_options
import nl.komenzie.pms.app.resources.property_type
import nl.komenzie.pms.shared.property.CreatePropertyRequest
import nl.komenzie.pms.shared.property.OptionInput
import nl.komenzie.pms.shared.property.PropertyType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NewPropertyDialog(
    onDismiss: () -> Unit,
    onCreate: (CreatePropertyRequest) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PropertyType.TEXT) }
    var all by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf("") }
    var typeMenu by remember { mutableStateOf(false) }
    val withOptions = type == PropertyType.SELECT || type == PropertyType.MULTI_SELECT
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.property_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = {
                    name = it
                }, singleLine = true, label = { Text(stringResource(Res.string.name)) }, modifier = Modifier.fillMaxWidth())
                Box {
                    TextButton(onClick = { typeMenu = true }) { Text(stringResource(Res.string.property_type) + ": " + typeLabel(type)) }
                    DropdownMenu(typeMenu, onDismissRequest = { typeMenu = false }) {
                        PropertyType.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(typeLabel(option)) }, onClick = {
                                type = option
                                typeMenu = false
                            })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.property_all_lists), modifier = Modifier.weight(1f))
                    Switch(all, onCheckedChange = { all = it })
                }
                AnimatedVisibility(withOptions) {
                    OutlinedTextField(value = options, onValueChange = {
                        options = it
                    }, minLines = 3, label = { Text(stringResource(Res.string.property_options)) }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onDismiss()
                    onCreate(
                        CreatePropertyRequest(
                            name = name.trim(),
                            type = type,
                            appliesToAllLists = all,
                            options =
                                if (withOptions) {
                                    options
                                        .lines()
                                        .map {
                                            it.trim()
                                        }.filter { it.isNotEmpty() }
                                        .distinct()
                                        .map {
                                            OptionInput(
                                                it,
                                            )
                                        }
                                } else {
                                    emptyList()
                                },
                        ),
                    )
                },
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
