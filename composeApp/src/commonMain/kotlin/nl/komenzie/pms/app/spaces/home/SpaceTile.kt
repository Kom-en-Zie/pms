package nl.komenzie.pms.app.spaces.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.parseHexColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.space_tile_counts
import nl.komenzie.pms.shared.space.SpaceDto
import org.jetbrains.compose.resources.stringResource

/** A sub-space as a Tractie tile: its name and how much is in it. */
@Composable
internal fun SpaceTile(
    space: SpaceDto,
    sections: Int,
    projects: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(modifier, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PmsIcons.Folder, null, tint = parseHexColor(space.color) ?: PmsTheme.colors.contentEmphasis)
                Spacer(Modifier.width(12.dp))
                Text(
                    space.name,
                    style = PmsTheme.type.subheading,
                    color = PmsTheme.colors.contentEmphasis,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(PmsIcons.ChevronRight, null, tint = PmsTheme.colors.contentSubtle)
            }
            Text(
                stringResource(Res.string.space_tile_counts, sections, projects),
                style = PmsTheme.type.bodySmall,
                color = PmsTheme.colors.contentSubtle,
            )
        }
    }
}
