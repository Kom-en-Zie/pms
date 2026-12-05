package nl.komenzie.pms.app.tasks.header

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.components.AvatarStack
import nl.komenzie.pms.app.components.StageMenu
import nl.komenzie.pms.app.components.priorityColor
import nl.komenzie.pms.app.components.priorityLabel
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.chip.AssistChip
import nl.komenzie.pms.app.designsystem.date.DateChip
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.priority_none
import nl.komenzie.pms.app.resources.task_assign
import nl.komenzie.pms.app.resources.task_no_due
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskPriority
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskChips(
    task: TaskDto,
    canEdit: Boolean,
    model: TaskModel,
) {
    val users by model.graph.users.users
        .collectAsState()
    val workflow by model.workflow.state.collectAsState()
    var priorityMenu by remember { mutableStateOf(false) }
    var assignMenu by remember { mutableStateOf(false) }
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).animateContentSize(Motion.fast()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StageMenu(
            workflow.valueOrNull?.stages?.firstOrNull {
                it.id == task.stageId
            },
            workflow.valueOrNull?.stages.orEmpty(),
            canEdit,
            model::setStage,
        )
        Box {
            AssistChip(
                onClick = { priorityMenu = true },
                enabled = canEdit,
                leadingIcon = {
                    Icon(
                        PmsIcons.Flag,
                        null,
                        Modifier.size(18.dp),
                        tint =
                            task.priority?.let { priorityColor(it) } ?: PmsTheme.colors.borderInput,
                    )
                },
                label = { Text(task.priority?.let { priorityLabel(it) } ?: stringResource(Res.string.priority_none)) },
            )
            DropdownMenu(priorityMenu, onDismissRequest = { priorityMenu = false }) {
                (TaskPriority.entries + null).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option?.let { priorityLabel(it) } ?: stringResource(Res.string.priority_none)) },
                        leadingIcon = {
                            Icon(
                                PmsIcons.Flag,
                                null,
                                tint =
                                    option?.let { priorityColor(it) } ?: PmsTheme.colors.borderInput,
                            )
                        },
                        onClick = {
                            priorityMenu = false
                            model.setPriority(option)
                        },
                    )
                }
            }
        }
        DateChip(task.dueDate, stringResource(Res.string.task_no_due), model::setDue, enabled = canEdit)
        Box {
            AssistChip(
                onClick = { assignMenu = true },
                enabled = canEdit,
                leadingIcon = if (task.assigneeIds.isEmpty()) ({ Icon(PmsIcons.Person, null, Modifier.size(18.dp)) }) else null,
                label = {
                    if (task.assigneeIds.isEmpty()) {
                        Text(stringResource(Res.string.task_assign))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AvatarStack(task.assigneeIds.map { model.graph.users.name(it) }, 20.dp)
                            if (task.assigneeIds.size == 1) Text(model.graph.users.name(task.assigneeIds.single()))
                        }
                    }
                },
            )
            DropdownMenu(assignMenu, onDismissRequest = { assignMenu = false }) {
                users.values.sortedBy { it.displayName.lowercase() }.forEach { user ->
                    DropdownMenuItem(
                        text = { Text(user.displayName) },
                        leadingIcon = { Avatar(user.displayName, 24.dp) },
                        trailingIcon = {
                            if (user.id in
                                task.assigneeIds
                            ) {
                                Icon(PmsIcons.Check, null, tint = PmsTheme.colors.contentEmphasis)
                            }
                        },
                        // Stays open so several people can be (un)assigned quickly.
                        onClick = { model.toggleAssignee(user.id) },
                    )
                }
            }
        }
    }
}
