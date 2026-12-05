package nl.komenzie.pms.app.tasks.sections

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.shared.link.ExternalLinkDto

/** A link to the web; tap to open it in a new tab. */
@Composable
internal fun LinkRow(
    link: ExternalLinkDto,
    canEdit: Boolean,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(PmsIcons.Link, null, tint = PmsTheme.colors.contentEmphasis)
        Spacer(Modifier.width(8.dp))
        Text(
            link.title ?: link.url ?: link.externalId ?: "",
            color = PmsTheme.colors.contentEmphasis,
            modifier = Modifier.weight(1f).clickable(onClick = onOpen),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (canEdit) IconButton(onClick = onRemove) { Icon(PmsIcons.Close, null) }
    }
}
