package nl.komenzie.pms.app.manage.workflows

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.stageColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_move_down
import nl.komenzie.pms.app.resources.action_move_up
import nl.komenzie.pms.app.resources.category_CANCELLED
import nl.komenzie.pms.app.resources.category_DONE
import nl.komenzie.pms.app.resources.category_IN_PROGRESS
import nl.komenzie.pms.app.resources.category_NOT_STARTED
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import org.jetbrains.compose.resources.stringResource

@Composable
private fun categoryLabel(category: StageCategory) =
    stringResource(
        when (category) {
            StageCategory.NOT_STARTED -> Res.string.category_NOT_STARTED
            StageCategory.IN_PROGRESS -> Res.string.category_IN_PROGRESS
            StageCategory.DONE -> Res.string.category_DONE
            StageCategory.CANCELLED -> Res.string.category_CANCELLED
        },
    )

@Composable
internal fun StageRow(
    workflow: WorkflowDto,
    stage: StageDto,
    own: Boolean,
    model: WorkflowsModel,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(stageColor(stage.color, stage.category)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stage.name)
            Text(
                categoryLabel(stage.category),
                style = PmsTheme.type.caption,
                color = PmsTheme.colors.contentSubtle,
            )
        }
        if (own) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = {
                        Text(
                            stringResource(Res.string.name),
                        )
                    }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = {
                        menu = false
                        renaming = true
                    })
                    StageCategory.entries.filter { it != stage.category }.forEach { category ->
                        DropdownMenuItem(text = { Text(categoryLabel(category)) }, onClick = {
                            menu = false
                            model.updateStage(workflow, stage, UpdateStageRequest(category = category))
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(Res.string.action_move_up)) }, onClick = {
                        menu = false
                        model.moveStage(workflow, stage, up = true)
                    })
                    DropdownMenuItem(text = { Text(stringResource(Res.string.action_move_down)) }, onClick = {
                        menu = false
                        model.moveStage(workflow, stage, up = false)
                    })
                    DropdownMenuItem(text = {
                        Text(
                            stringResource(Res.string.action_delete),
                            color = PmsTheme.colors.error,
                        )
                    }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), stage.name, onDismiss = {
            renaming = false
        }) { model.updateStage(workflow, stage, UpdateStageRequest(name = it)) }
    }
}
