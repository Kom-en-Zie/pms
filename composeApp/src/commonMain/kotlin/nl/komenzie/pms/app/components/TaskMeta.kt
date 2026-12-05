package nl.komenzie.pms.app.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.task.TaskDto

/** Due date, priority, subtasks and assignees in one compact line (only what is set). */
@Composable
fun TaskMeta(
    task: TaskDto,
    assignees: List<String>,
) {
    val hasAny = task.dueDate != null || task.subtaskCount > 0 || assignees.isNotEmpty() || task.priority != null
    if (!hasAny) return
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PriorityFlag(task.priority)
        task.dueDate?.let { DueDate(it, task.completedAt != null) }
        if (task.subtaskCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PmsIcons.Subtask, null, Modifier.size(14.dp), tint = PmsTheme.colors.contentSubtle)
                Text(
                    task.subtaskCount.toString(),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
        }
        if (assignees.isNotEmpty()) AvatarStack(assignees, 20.dp)
    }
}
