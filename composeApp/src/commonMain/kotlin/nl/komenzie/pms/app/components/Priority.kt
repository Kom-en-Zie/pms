package nl.komenzie.pms.app.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.priority_HIGH
import nl.komenzie.pms.app.resources.priority_LOW
import nl.komenzie.pms.app.resources.priority_NORMAL
import nl.komenzie.pms.app.resources.priority_URGENT
import nl.komenzie.pms.shared.task.TaskPriority
import org.jetbrains.compose.resources.stringResource

@Composable
fun priorityColor(priority: TaskPriority): Color =
    when (priority) {
        TaskPriority.URGENT -> PmsTheme.colors.error
        TaskPriority.HIGH -> PmsTheme.colors.warning
        TaskPriority.NORMAL -> PmsTheme.colors.contentEmphasis
        TaskPriority.LOW -> PmsTheme.colors.contentSubtle
    }

@Composable
fun priorityLabel(priority: TaskPriority): String =
    stringResource(
        when (priority) {
            TaskPriority.URGENT -> Res.string.priority_URGENT
            TaskPriority.HIGH -> Res.string.priority_HIGH
            TaskPriority.NORMAL -> Res.string.priority_NORMAL
            TaskPriority.LOW -> Res.string.priority_LOW
        },
    )

/** A flag in the priority colour (urgent and high only, to keep rows calm). */
@Composable
fun PriorityFlag(priority: TaskPriority?) {
    if (priority == TaskPriority.URGENT || priority == TaskPriority.HIGH) {
        Icon(PmsIcons.Flag, priorityLabel(priority), tint = priorityColor(priority), modifier = Modifier.size(16.dp))
    }
}
