package nl.komenzie.pms.app.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.attachment.AttachmentDto

/** A square preview of a file: the image itself, or a file icon for anything else. */
@Composable
fun FileThumbnail(
    file: AttachmentDto,
    size: Dp = 48.dp,
) {
    if (file.contentType.startsWith("image/")) {
        AttachmentImage(file.id, file.fileName, Modifier.size(size), maxHeight = size, crop = true)
    } else {
        Box(
            Modifier.size(size).clip(PmsTheme.shapes.medium).background(PmsTheme.colors.emphasisSecondary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(PmsIcons.File, null, tint = PmsTheme.colors.contentEmphasis)
        }
    }
}
