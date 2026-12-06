package nl.komenzie.pms.app.tasks.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_properties
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection
import nl.komenzie.pms.app.tasks.properties.PropertyEditor
import nl.komenzie.pms.shared.task.TaskDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PropertiesSection(
    task: TaskDto,
    canEdit: Boolean,
    model: TaskModel,
) {
    val properties by model.properties.state.collectAsState()
    val shown = properties.valueOrNull.orEmpty()
    if (shown.isEmpty()) return
    TaskSectionFrame(TaskSection.PROPERTIES, stringResource(Res.string.task_properties), empty = false, model) {
        Column(Modifier.widthIn(max = ReadableWidth), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            shown.forEach { property ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        property.definition.name + if (property.required) " *" else "",
                        style = PmsTheme.type.body,
                        color = PmsTheme.colors.contentSubtle,
                        modifier = Modifier.width(140.dp).padding(end = 12.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(Modifier.weight(1f)) { PropertyEditor(property, task.properties[property.definition.id], canEdit, model) }
                }
            }
        }
    }
}
