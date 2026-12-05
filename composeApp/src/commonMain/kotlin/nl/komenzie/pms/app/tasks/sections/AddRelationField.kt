package nl.komenzie.pms.app.tasks.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_relation_add
import nl.komenzie.pms.shared.task.TaskRelationType
import org.jetbrains.compose.resources.stringResource

/** Relates this task to another by its number, with the kind of relation picked from a menu. */
@Composable
internal fun AddRelationField(onAdd: (number: Long, type: TaskRelationType) -> Unit) {
    var number by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TaskRelationType.RELATES_TO) }
    var typeMenu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            TextButton(onClick = { typeMenu = true }) { Text(relationLabel(type)) }
            DropdownMenu(typeMenu, onDismissRequest = { typeMenu = false }) {
                TaskRelationType.entries.forEach { option ->
                    DropdownMenuItem(text = { Text(relationLabel(option)) }, onClick = {
                        type = option
                        typeMenu = false
                    })
                }
            }
        }
        OutlinedTextField(
            value = number,
            onValueChange = { number = it.filter(Char::isDigit) },
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.task_relation_add)) },
            prefix = { Text("#") },
            modifier =
                Modifier.weight(1f).onEnter {
                    number.toLongOrNull()?.let { onAdd(it, type) }
                    number = ""
                },
        )
    }
}
