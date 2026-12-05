package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.chip.AssistChip
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.parseHexColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.property_choose
import nl.komenzie.pms.app.resources.property_empty
import nl.komenzie.pms.shared.property.PropertyOptionDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** One option out of a list, picked from a menu. */
@Composable
internal fun SelectPropertyEditor(
    options: List<PropertyOptionDto>,
    selectedId: Uuid?,
    canEdit: Boolean,
    onChange: (Uuid?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val selected = options.firstOrNull { it.id == selectedId }
    Box {
        AssistChip(
            onClick = { open = true },
            enabled = canEdit,
            leadingIcon =
                selected?.color?.let { color ->
                    { Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(color)!!)) }
                },
            label = { Text(selected?.label ?: stringResource(Res.string.property_choose)) },
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(stringResource(Res.string.property_empty)) }, onClick = {
                open = false
                onChange(null)
            })
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option.label) }, onClick = {
                    open = false
                    onChange(option.id)
                })
            }
        }
    }
}
