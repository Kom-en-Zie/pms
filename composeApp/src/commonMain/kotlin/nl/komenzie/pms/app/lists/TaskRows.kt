package nl.komenzie.pms.app.lists

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.QuickAdd
import nl.komenzie.pms.app.components.StageMenu
import nl.komenzie.pms.app.components.TaskMeta
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.Checkbox
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.list_completed_count
import nl.komenzie.pms.app.resources.list_empty
import nl.komenzie.pms.app.resources.task_quick_add
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun TaskRows(
    all: List<TaskDto>,
    stages: List<StageDto>,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    showCompleted: Boolean,
    setShowCompleted: (Boolean) -> Unit,
    model: TaskListModel,
    open: (TaskDto) -> Unit,
) {
    val topLevel = all.filter { it.parentTaskId == null && it.archivedAt == null }
    val openTasks = topLevel.filter { it.completedAt == null }.sortedWith(compareBy({ it.position }, { it.number }))
    val done = topLevel.filter { it.completedAt != null }.sortedByDescending { it.completedAt }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        if (canEdit) {
            item(key = "quick-add") { QuickAdd(stringResource(Res.string.task_quick_add), Modifier.padding(16.dp)) { model.quickAdd(it) } }
        }
        if (openTasks.isEmpty() && done.isEmpty()) item(key = "empty") { EmptyState(stringResource(Res.string.list_empty)) }
        items(openTasks, key = { it.id.toString() }) { task ->
            TaskRow(task, stages, task.id == selected, task.id in pending, canEdit, model, {
                open(task)
            }, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
        }
        if (done.isNotEmpty()) {
            item(key = "done-toggle") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            setShowCompleted(
                                !showCompleted,
                            )
                        }.padding(horizontal = 16.dp, vertical = 12.dp)
                        .animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rotation by animateFloatAsState(if (showCompleted) 0f else -90f, Motion.fast())
                    Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation), tint = PmsTheme.colors.contentSubtle)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.list_completed_count, done.size),
                        style = PmsTheme.type.label,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
            }
            if (showCompleted) {
                items(done, key = { it.id.toString() }) { task ->
                    TaskRow(task, stages, task.id == selected, task.id in pending, canEdit, model, {
                        open(task)
                    }, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    task: TaskDto,
    stages: List<StageDto>,
    selected: Boolean,
    pending: Boolean,
    canEdit: Boolean,
    model: TaskListModel,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = task.completedAt != null
    val fade by animateFloatAsState(if (done || pending) 0.55f else 1f, Motion.fast())
    val background by animateColorAsState(
        if (selected) PmsTheme.colors.selected else PmsTheme.colors.background,
        Motion.fast(),
    )
    val users by model.graph.users.users
        .collectAsState()
    Column(modifier.background(background)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = !pending,
                    onClick = onOpen,
                ).heightIn(min = 56.dp)
                .padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = done, onCheckedChange = { model.toggleDone(task) }, enabled = canEdit && !pending)
            Column(Modifier.weight(1f).alpha(fade).padding(vertical = 8.dp)) {
                Text(
                    task.title,
                    style = PmsTheme.type.body,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                TaskMeta(task, users.let { map -> task.assigneeIds.mapNotNull { map[it]?.displayName } })
            }
            StageMenu(model.stage(task.stageId), stages, enabled = canEdit && !pending) { model.setStage(task, it) }
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), color = PmsTheme.colors.borderSubtle)
    }
}
