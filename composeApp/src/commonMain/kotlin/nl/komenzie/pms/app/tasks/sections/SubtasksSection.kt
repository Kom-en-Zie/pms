package nl.komenzie.pms.app.tasks.sections

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.QuickAdd
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.Checkbox
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_subtask_add
import nl.komenzie.pms.app.resources.task_subtasks
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SubtasksSection(
    canEdit: Boolean,
    model: TaskModel,
) {
    val subtasks by model.subtasks.items.state
        .collectAsState()
    val all =
        subtasks.valueOrNull.orEmpty().filter { it.archivedAt == null }.sortedWith(
            compareBy({ it.completedAt != null }, { it.position }),
        )
    if (all.isEmpty() && !canEdit) return
    TaskSectionFrame(
        TaskSection.SUBTASKS,
        stringResource(Res.string.task_subtasks),
        empty = all.isEmpty(),
        model = model,
        summary = if (all.isNotEmpty()) "${all.count { it.completedAt != null }}/${all.size}" else null,
    ) {
        Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast())) {
            all.forEach { sub ->
                val done = sub.completedAt != null
                val fade by animateFloatAsState(if (done) 0.55f else 1f, Motion.fast())
                Row(
                    Modifier.fillMaxWidth().clickable { model.openTask(sub.id) }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(done, onCheckedChange = { model.subtasks.toggle(sub) }, enabled = canEdit)
                    Text(
                        sub.title,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = PmsTheme.colors.content.copy(alpha = fade),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (canEdit) QuickAdd(stringResource(Res.string.task_subtask_add), Modifier.padding(top = 4.dp), model.subtasks::add)
        }
    }
}
