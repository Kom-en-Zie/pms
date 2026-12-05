package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

enum class MessageKind { Info, Success, Warning, Error }

/** Tractie's inline message: a tinted block with a coloured edge and an icon. */
@Composable
fun InlineMessage(
    text: String,
    kind: MessageKind,
    modifier: Modifier = Modifier,
) {
    val colors = PmsTheme.colors
    val (accent, fill, icon) =
        when (kind) {
            MessageKind.Info -> Triple(colors.info, colors.infoSubtle, PmsIcons.Info)
            MessageKind.Success -> Triple(colors.success, colors.successSubtle, PmsIcons.Success)
            MessageKind.Warning -> Triple(colors.warning, colors.warningSubtle, PmsIcons.Warning)
            MessageKind.Error -> Triple(colors.error, colors.errorSubtle, PmsIcons.Error)
        }
    Row(
        modifier
            .clip(PmsTheme.shapes.medium)
            .background(fill)
            .drawBehind { drawRect(accent, size = Size(4.dp.toPx(), size.height)) }
            .padding(start = Space.L, end = Space.L, top = Space.M, bottom = Space.M),
        horizontalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = accent)
        Text(text, style = PmsTheme.type.bodySmall, color = colors.content)
    }
}
