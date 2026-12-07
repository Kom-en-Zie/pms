package nl.komenzie.pms.app.lists.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.StageMenu
import nl.komenzie.pms.app.components.TaskMeta
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageDto

/**
 * A task on the board: its title, what is set on it, and its stage, which can also be changed from
 * here (the alternative to dragging). Without [onClick] it is only a picture, as while it is dragged.
 */
@Composable
internal fun BoardCard(
    task: TaskDto,
    stage: StageDto,
    stages: List<StageDto>,
    assignees: List<String>,
    selected: Boolean,
    enabled: Boolean,
    canEdit: Boolean,
    onClick: (() -> Unit)?,
    onStage: (StageDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, enabled = enabled, selected = selected, modifier = modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                task.title,
                style = PmsTheme.type.body,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { TaskMeta(task, assignees) }
                StageMenu(stage, stages, enabled = canEdit && enabled, onSelect = onStage)
            }
        }
    }
}
