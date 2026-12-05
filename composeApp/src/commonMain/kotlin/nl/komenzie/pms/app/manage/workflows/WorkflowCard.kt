package nl.komenzie.pms.app.manage.workflows

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.onEnter
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.OutlinedTextField
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.AlertDialog
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.stageColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.stage_delete_move_to
import nl.komenzie.pms.app.resources.stage_new
import nl.komenzie.pms.app.resources.workflow_inherited
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WorkflowCard(
    workflow: WorkflowDto,
    own: Boolean,
    model: WorkflowsModel,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StageDto?>(null) }
    val rotation by animateFloatAsState(if (open) 0f else -90f, Motion.fast())
    Card(modifier.widthIn(max = ReadableWidth).fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(workflow.name, style = PmsTheme.type.subheading)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    workflow.stages.forEach { Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(it.color, it.category))) }
                }
            }
            if (!own) {
                Text(
                    stringResource(Res.string.workflow_inherited),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
            if (own) IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, null) }
        }
        AnimatedVisibility(
            open,
            enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
            exit =
                shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                workflow.stages.forEach { stage -> StageRow(workflow, stage, own, model, onDelete = { deleting = stage }) }
                if (own) {
                    var name by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.stage_new)) },
                        leadingIcon = { Icon(PmsIcons.Add, null) },
                        modifier =
                            Modifier.fillMaxWidth().padding(vertical = 8.dp).onEnter {
                                if (name.isNotBlank()) {
                                    model.addStage(workflow, name.trim())
                                    name = ""
                                }
                            },
                    )
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), workflow.name, onDismiss = {
            renaming = false
        }) { model.renameWorkflow(workflow, it) }
    }
    deleting?.let { stage ->
        var target by remember { mutableStateOf(workflow.stages.firstOrNull { it.id != stage.id }) }
        var menu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stage.name) },
            text = {
                Column {
                    Text(stringResource(Res.string.stage_delete_move_to))
                    Box {
                        TextButton(onClick = { menu = true }) { Text(target?.name ?: "") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            workflow.stages.filter { it.id != stage.id }.forEach { option ->
                                DropdownMenuItem(text = { Text(option.name) }, onClick = {
                                    target = option
                                    menu = false
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    target?.let { model.deleteStage(workflow, stage, it) }
                    deleting = null
                }) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
}
