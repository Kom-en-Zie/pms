package nl.komenzie.pms.app.spaces

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.date.DateChip
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.overlay.AlertDialog
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.list_end
import nl.komenzie.pms.app.resources.list_from_template
import nl.komenzie.pms.app.resources.list_kind_project_hint
import nl.komenzie.pms.app.resources.list_kind_section_hint
import nl.komenzie.pms.app.resources.list_start
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.none
import nl.komenzie.pms.app.resources.project_new
import nl.komenzie.pms.app.resources.section_new
import nl.komenzie.pms.shared.list.CreateTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NewListDialog(
    kind: TaskListKind,
    templates: List<TaskListDto>,
    onDismiss: () -> Unit,
    onCreate: (CreateTaskListRequest) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var start by remember { mutableStateOf<LocalDate?>(null) }
    var end by remember { mutableStateOf<LocalDate?>(null) }
    var template by remember { mutableStateOf<TaskListDto?>(null) }
    var templateMenu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun submit() {
        if (name.isBlank()) return
        onDismiss()
        onCreate(
            CreateTaskListRequest(
                kind = kind,
                name = name.trim(),
                startDate = start.takeIf { kind == TaskListKind.PROJECT },
                endDate = end.takeIf { kind == TaskListKind.PROJECT },
                templateId = template?.id,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (kind == TaskListKind.PROJECT) Res.string.project_new else Res.string.section_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(
                        if (kind ==
                            TaskListKind.SECTION
                        ) {
                            Res.string.list_kind_section_hint
                        } else {
                            Res.string.list_kind_project_hint
                        },
                    ),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).onEnter(::submit),
                )
                androidx.compose.animation.AnimatedVisibility(
                    kind == TaskListKind.PROJECT,
                    enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
                    exit = shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateChip(start, stringResource(Res.string.list_start), { start = it })
                            DateChip(end, stringResource(Res.string.list_end), { end = it })
                        }
                        if (templates.isNotEmpty()) {
                            Box {
                                TextButton(onClick = { templateMenu = true }) {
                                    Text(
                                        stringResource(Res.string.list_from_template) + ": " +
                                            (template?.name ?: stringResource(Res.string.none)),
                                    )
                                }
                                DropdownMenu(templateMenu, onDismissRequest = { templateMenu = false }) {
                                    DropdownMenuItem(text = { Text(stringResource(Res.string.none)) }, onClick = {
                                        template = null
                                        templateMenu = false
                                    })
                                    templates.forEach { option ->
                                        DropdownMenuItem(text = { Text(option.name) }, onClick = {
                                            template = option
                                            templateMenu = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = name.isNotBlank(),
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
