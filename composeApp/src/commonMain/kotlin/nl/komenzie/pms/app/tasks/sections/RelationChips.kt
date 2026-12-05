package nl.komenzie.pms.app.tasks.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.chip.InputChip
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.relation_BLOCKS
import nl.komenzie.pms.app.resources.relation_DUPLICATES
import nl.komenzie.pms.app.resources.relation_RELATES_TO
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.task.TaskRelationType
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** A chip per related task ("blocks #12 Lamp vervangen"); tap to open, × to remove. */
@Composable
internal fun RelationChips(
    relations: List<TaskRelationDto>,
    related: Map<Uuid, TaskDto>,
    taskId: Uuid,
    canEdit: Boolean,
    onOpen: (Uuid) -> Unit,
    onRemove: (Uuid) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        relations.forEach { relation ->
            val other = if (relation.fromTaskId == taskId) relation.toTaskId else relation.fromTaskId
            InputChip(
                selected = false,
                onClick = { onOpen(other) },
                label = {
                    val task = related[other]
                    Text(
                        relationLabel(relation.type) + " " + (task?.let { "#${it.number} ${it.title}" } ?: "…"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon =
                    if (canEdit) {
                        { Icon(PmsIcons.Close, null, Modifier.size(16.dp).clickable { onRemove(relation.id) }) }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
internal fun relationLabel(type: TaskRelationType): String =
    stringResource(
        when (type) {
            TaskRelationType.BLOCKS -> Res.string.relation_BLOCKS
            TaskRelationType.RELATES_TO -> Res.string.relation_RELATES_TO
            TaskRelationType.DUPLICATES -> Res.string.relation_DUPLICATES
        },
    )
