package nl.komenzie.pms.app.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.QuickAdd
import nl.komenzie.pms.app.components.StageChip
import nl.komenzie.pms.app.components.StageMenu
import nl.komenzie.pms.app.components.TaskMeta
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.list_no_tasks_in_stage
import nl.komenzie.pms.app.resources.task_quick_add
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun Board(
    tasks: List<TaskDto>,
    stages: List<StageDto>,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    model: TaskListModel,
    open: (TaskDto) -> Unit,
) {
    val byStage = tasks.groupBy { it.stageId }
    val users by model.graph.users.users
        .collectAsState()
    LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(stages, key = { it.id.toString() }) { stage ->
            val column = byStage[stage.id].orEmpty().sortedWith(compareBy({ it.position }, { it.number }))
            Surface(
                Modifier.width(280.dp).fillMaxHeight(),
                color = PmsTheme.colors.backgroundSunken,
                shape = PmsTheme.shapes.large,
            ) {
                Column(Modifier.padding(8.dp)) {
                    Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        StageChip(stage)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            column.size.toString(),
                            style = PmsTheme.type.bodySmall,
                            color = PmsTheme.colors.contentSubtle,
                        )
                    }
                    if (canEdit && stage.category == StageCategory.NOT_STARTED && stage.id ==
                        model.workflow.value
                            ?.initialStage
                            ?.id
                    ) {
                        QuickAdd(
                            stringResource(Res.string.task_quick_add).substringBefore(" ("),
                            Modifier.padding(vertical = 4.dp),
                        ) { model.quickAdd(it) }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (column.isEmpty()) item { EmptyState(stringResource(Res.string.list_no_tasks_in_stage)) }
                        items(column, key = { it.id.toString() }) { task ->
                            Card(
                                onClick = { open(task) },
                                enabled = task.id !in pending,
                                selected = task.id == selected,
                                modifier = Modifier.fillMaxWidth().animateItem(Motion.fast(), Motion.placement, Motion.fast()),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        task.title,
                                        style = PmsTheme.type.body,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.weight(1f)) { TaskMeta(task, task.assigneeIds.mapNotNull { users[it]?.displayName }) }
                                        StageMenu(stage, stages, enabled = canEdit && task.id !in pending) { model.setStage(task, it) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
