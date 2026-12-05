package nl.komenzie.pms.app.tasks.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.FileThumbnail
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatSize
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_open
import nl.komenzie.pms.app.resources.attachment_delete_permanently
import nl.komenzie.pms.app.resources.usage_COMMENT
import nl.komenzie.pms.app.resources.usage_DESCRIPTION
import nl.komenzie.pms.app.resources.usage_PROPERTY
import nl.komenzie.pms.app.resources.usage_UPLOAD
import nl.komenzie.pms.shared.attachment.AttachmentSource
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import org.jetbrains.compose.resources.stringResource

/** A file of the task: thumbnail, name, size and where it is used, with a menu to open or delete it. */
@Composable
internal fun AttachmentRow(
    entry: TaskAttachmentDto,
    mayDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onDeletePermanently: () -> Unit,
) {
    val file = entry.attachment
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(PmsTheme.shapes.medium)
            .clickable(onClick = onOpen)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileThumbnail(file)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(file.fileName, style = PmsTheme.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                formatSize(file.sizeBytes) + " · " +
                    entry.usages
                        .map { it.source }
                        .distinct()
                        .map { usageLabel(it) }
                        .joinToString(", "),
                style = PmsTheme.type.caption,
                color = PmsTheme.colors.contentSubtle,
            )
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = {
                    Text(
                        stringResource(Res.string.action_open),
                    )
                }, leadingIcon = { Icon(PmsIcons.OpenInNew, null) }, onClick = {
                    menu = false
                    onOpen()
                })
                if (mayDelete) {
                    DropdownMenuItem(text = {
                        Text(
                            stringResource(Res.string.action_delete),
                        )
                    }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = {
                        menu = false
                        onDelete()
                    })
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.attachment_delete_permanently), color = PmsTheme.colors.error) },
                        leadingIcon = { Icon(PmsIcons.Delete, null, tint = PmsTheme.colors.error) },
                        onClick = {
                            menu = false
                            onDeletePermanently()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun usageLabel(source: AttachmentSource): String =
    stringResource(
        when (source) {
            AttachmentSource.UPLOAD -> Res.string.usage_UPLOAD
            AttachmentSource.DESCRIPTION -> Res.string.usage_DESCRIPTION
            AttachmentSource.COMMENT -> Res.string.usage_COMMENT
            AttachmentSource.PROPERTY -> Res.string.usage_PROPERTY
        },
    )
