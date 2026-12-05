package nl.komenzie.pms.app.manage.general

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.input.Switch
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.ConfirmDialog
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.manage.ManageModel
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_rename
import nl.komenzie.pms.app.resources.manage_archive_space
import nl.komenzie.pms.app.resources.manage_delete_space
import nl.komenzie.pms.app.resources.manage_delete_space_confirm
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.org_name
import nl.komenzie.pms.app.resources.task_description_empty
import nl.komenzie.pms.app.richtext.EditableRichText
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.space.UpdateSpaceRequest
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun GeneralTab(
    space: SpaceDto,
    model: ManageModel,
) {
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    // The global space is Kom en Zie itself: it keeps its name and can't be archived or deleted.
    val global = space.kind == SpaceKind.GLOBAL
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Column(Modifier.widthIn(max = ReadableWidth), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (global) stringResource(Res.string.org_name) else space.name,
                        style = PmsTheme.type.heading,
                        modifier = Modifier.weight(1f),
                    )
                    if (!global) {
                        IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, stringResource(Res.string.action_rename)) }
                    }
                }
                EditableRichText(
                    text = space.description,
                    placeholder = stringResource(Res.string.task_description_empty),
                    canEdit = true,
                    onSave = { model.updateSpace(UpdateSpaceRequest(description = it)) },
                    onOpenAttachment = { model.graph.platform.openInNewTab(model.graph.api.contentUrl(it)) },
                )
                if (!global) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.manage_archive_space), modifier = Modifier.weight(1f))
                        Switch(space.archivedAt != null, onCheckedChange = { model.updateSpace(UpdateSpaceRequest(archived = it)) })
                    }
                    TextButton(onClick = { deleting = true }, destructive = true) {
                        Icon(PmsIcons.Delete, null, Modifier.size(20.dp))
                        Text(stringResource(Res.string.manage_delete_space))
                    }
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), space.name, onDismiss = {
            renaming = false
        }) { model.updateSpace(UpdateSpaceRequest(name = it)) }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(Res.string.manage_delete_space),
            stringResource(Res.string.manage_delete_space_confirm),
            stringResource(Res.string.action_delete),
            onConfirm = model::deleteSpace,
            onDismiss = { deleting = false },
        )
    }
}
