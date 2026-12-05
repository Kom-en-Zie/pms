package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.chip.FilterChip
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.shared.property.PropertyOptionDto
import kotlin.uuid.Uuid

/** Any number of options, each a filter chip that toggles. */
@Composable
internal fun MultiSelectPropertyEditor(
    options: List<PropertyOptionDto>,
    selected: List<Uuid>,
    canEdit: Boolean,
    onChange: (List<Uuid>) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            FilterChip(
                selected = option.id in selected,
                onClick = { onChange(if (option.id in selected) selected - option.id else selected + option.id) },
                enabled = canEdit,
                label = { Text(option.label) },
            )
        }
    }
}
