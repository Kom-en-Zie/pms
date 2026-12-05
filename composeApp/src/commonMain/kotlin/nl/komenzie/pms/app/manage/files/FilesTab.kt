package nl.komenzie.pms.app.manage.files

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.ConfirmDialog
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatDate
import nl.komenzie.pms.app.format.formatSize
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_restore
import nl.komenzie.pms.app.resources.attachment_delete_permanently
import nl.komenzie.pms.app.resources.attachment_delete_permanently_confirm
import nl.komenzie.pms.app.resources.attachment_delete_permanently_title
import nl.komenzie.pms.app.resources.files_deleted_by
import nl.komenzie.pms.app.resources.files_empty
import nl.komenzie.pms.app.resources.files_purge_after
import nl.komenzie.pms.shared.attachment.DeletedAttachmentDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FilesTab(model: DeletedFilesModel) {
    val deleted by model.deleted.state.collectAsState()
    var purging by remember { mutableStateOf<DeletedAttachmentDto?>(null) }
    val all = deleted.valueOrNull.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        if (all.isEmpty()) item { EmptyState(stringResource(Res.string.files_empty)) }
        items(all, key = { it.attachment.id.toString() }) { file ->
            Row(
                Modifier
                    .widthIn(
                        max = ReadableWidth,
                    ).fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .animateItem(Motion.fast(), Motion.placement, Motion.fast()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PmsIcons.File, null, tint = PmsTheme.colors.contentSubtle)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.attachment.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        formatSize(file.attachment.sizeBytes) + " · " +
                            stringResource(Res.string.files_deleted_by, model.graph.users.name(file.deletedBy)) +
                            " · " +
                            stringResource(
                                Res.string.files_purge_after,
                                formatDate(file.purgeAfter.toLocalDateTime(TimeZone.currentSystemDefault()).date),
                            ),
                        style = PmsTheme.type.caption,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
                TextButton(onClick = { model.restore(file) }) { Text(stringResource(Res.string.action_restore)) }
                IconButton(onClick = {
                    purging = file
                }) {
                    Icon(
                        PmsIcons.Delete,
                        stringResource(Res.string.attachment_delete_permanently),
                        tint = PmsTheme.colors.error,
                    )
                }
            }
        }
    }
    purging?.let { file ->
        ConfirmDialog(
            stringResource(Res.string.attachment_delete_permanently_title),
            file.attachment.fileName + "\n\n" + stringResource(Res.string.attachment_delete_permanently_confirm),
            stringResource(Res.string.attachment_delete_permanently),
            onConfirm = { model.purge(file) },
            onDismiss = { purging = null },
        )
    }
}
