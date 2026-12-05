package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.chip.InputChip
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.attachment_missing
import nl.komenzie.pms.app.resources.property_add_file
import nl.komenzie.pms.app.tasks.TaskFiles
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** Files: a chip per file (tap to open, × to remove) and a button to upload more. */
@Composable
internal fun AttachmentsPropertyEditor(
    ids: List<Uuid>,
    canEdit: Boolean,
    files: TaskFiles,
    onChange: (List<Uuid>) -> Unit,
    onUpload: (current: List<Uuid>) -> Unit,
) {
    val attachments by files.attachments.state.collectAsState()
    val known = attachments.valueOrNull.orEmpty().associateBy { it.attachment.id }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ids.forEach { fileId ->
            InputChip(
                selected = false,
                onClick = { files.open(fileId) },
                avatar = { Icon(PmsIcons.File, null, Modifier.size(18.dp)) },
                label = {
                    Text(
                        known[fileId]?.attachment?.fileName ?: stringResource(Res.string.attachment_missing),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingIcon =
                    if (canEdit) {
                        { Icon(PmsIcons.Close, null, Modifier.size(16.dp).clickable { onChange(ids - fileId) }) }
                    } else {
                        null
                    },
            )
        }
        if (canEdit) {
            TextButton(onClick = { onUpload(ids) }) { Text(stringResource(Res.string.property_add_file)) }
        }
    }
}
