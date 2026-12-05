package nl.komenzie.pms.app.lists

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_more
import nl.komenzie.pms.app.resources.action_rename
import nl.komenzie.pms.app.resources.list_archive
import nl.komenzie.pms.app.resources.list_delete
import nl.komenzie.pms.app.resources.list_hide_completed
import nl.komenzie.pms.app.resources.list_set_status
import nl.komenzie.pms.app.resources.list_show_completed
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import org.jetbrains.compose.resources.stringResource

/** The list's menu: show finished tasks, project status, rename, archive and (managers) delete. */
@Composable
internal fun TaskListMenu(
    list: TaskListDto,
    showCompleted: Boolean,
    canEdit: Boolean,
    canManage: Boolean,
    onToggleCompleted: () -> Unit,
    onSetStatus: (TaskListStatus) -> Unit,
    onRename: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }

    fun item(action: () -> Unit): () -> Unit =
        {
            menu = false
            action()
        }
    Box {
        IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, stringResource(Res.string.action_more)) }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (showCompleted) Res.string.list_hide_completed else Res.string.list_show_completed)) },
                onClick = item(onToggleCompleted),
            )
            if (canEdit) {
                if (list.kind == TaskListKind.PROJECT) {
                    TaskListStatus.entries.filter { it != list.status }.forEach { status ->
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.list_set_status, statusLabel(status))) },
                            onClick = item { onSetStatus(status) },
                        )
                    }
                }
                DropdownMenuItem(text = {
                    Text(stringResource(Res.string.action_rename))
                }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = item(onRename))
                DropdownMenuItem(text = {
                    Text(stringResource(Res.string.list_archive))
                }, leadingIcon = { Icon(PmsIcons.Archive, null) }, onClick = item(onArchive))
            }
            if (canManage) {
                DropdownMenuItem(text = {
                    Text(stringResource(Res.string.list_delete))
                }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = item(onDelete))
            }
        }
    }
}
