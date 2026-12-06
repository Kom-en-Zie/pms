package nl.komenzie.pms.app.tasks.sections

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.feedback.LinearProgressIndicator
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.ConfirmDialog
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.attachment_delete_permanently
import nl.komenzie.pms.app.resources.attachment_delete_permanently_confirm
import nl.komenzie.pms.app.resources.attachment_delete_permanently_title
import nl.komenzie.pms.app.resources.task_attachments
import nl.komenzie.pms.app.resources.task_attachments_empty
import nl.komenzie.pms.app.resources.task_upload
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AttachmentsSection(
    canEdit: Boolean,
    isManager: Boolean,
    model: TaskModel,
) {
    val files by model.files.attachments.state
        .collectAsState()
    val all = files.valueOrNull.orEmpty()
    var purging by remember { mutableStateOf<TaskAttachmentDto?>(null) }
    TaskSectionFrame(
        TaskSection.ATTACHMENTS,
        stringResource(Res.string.task_attachments),
        empty = all.isEmpty(),
        model = model,
        summary = if (all.isNotEmpty()) "${all.size}" else null,
        trailing = {
            if (canEdit) {
                TextButton(onClick = {
                    // Open the section, so the upload's progress and the new file show.
                    model.sections.expand(TaskSection.ATTACHMENTS)
                    model.files.upload()
                }) {
                    Icon(PmsIcons.Attach, null, Modifier.size(20.dp))
                    Text(stringResource(Res.string.task_upload))
                }
            }
        },
    ) {
        Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (model.files.uploading.intValue > 0) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (all.isEmpty()) {
                Text(
                    stringResource(Res.string.task_attachments_empty),
                    style = PmsTheme.type.body,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
            all.forEach { entry ->
                val file = entry.attachment
                AttachmentRow(
                    entry = entry,
                    mayDelete = canEdit && (file.uploadedBy == model.graph.me.user.id || isManager),
                    onOpen = { model.files.open(file.id) },
                    onDelete = { model.files.delete(file.id) },
                    onDeletePermanently = { purging = entry },
                )
            }
        }
    }
    purging?.let { entry ->
        ConfirmDialog(
            stringResource(Res.string.attachment_delete_permanently_title),
            entry.attachment.fileName + "\n\n" + stringResource(Res.string.attachment_delete_permanently_confirm),
            stringResource(Res.string.attachment_delete_permanently),
            onConfirm = { model.files.deletePermanently(entry.attachment.id) },
            onDismiss = { purging = null },
        )
    }
}
