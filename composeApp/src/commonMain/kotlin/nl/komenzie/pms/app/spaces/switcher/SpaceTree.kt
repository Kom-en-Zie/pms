package nl.komenzie.pms.app.spaces.switcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.designsystem.theme.parseHexColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.org_name
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** All spaces as a tree under Kom en Zie; branches fold open and closed. */
@Composable
fun SpaceTree(
    spaces: List<SpaceDto>,
    current: Uuid,
    onSelect: (Uuid) -> Unit,
) {
    val visible = spaces.filter { it.kind == SpaceKind.SPACE && it.archivedAt == null }
    val ids = visible.mapTo(HashSet()) { it.id }
    // A space whose parent the user can't see hangs directly under Kom en Zie.
    val children =
        visible
            .groupBy { space -> space.parentId?.takeIf { it in ids } ?: WellKnownIds.GLOBAL_SPACE }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.position }, { it.name.lowercase() })) }
    var collapsed by remember { mutableStateOf(setOf<Uuid>()) }

    TreeRow(
        name = stringResource(Res.string.org_name),
        icon = { Icon(PmsIcons.Church, null, Modifier.size(20.dp)) },
        depth = 0,
        selected = current == WellKnownIds.GLOBAL_SPACE,
        expanded = null,
        onToggle = {},
        onClick = { onSelect(WellKnownIds.GLOBAL_SPACE) },
    )

    fun rows(
        parent: Uuid,
        depth: Int,
    ): List<Pair<SpaceDto, Int>> =
        children[parent].orEmpty().flatMap { space ->
            listOf(space to depth) + if (space.id in collapsed) emptyList() else rows(space.id, depth + 1)
        }
    rows(WellKnownIds.GLOBAL_SPACE, 1).forEach { (space, depth) ->
        val hasChildren = children[space.id].orEmpty().isNotEmpty()
        TreeRow(
            name = space.name,
            icon = {
                Icon(
                    PmsIcons.Folder,
                    null,
                    Modifier.size(20.dp),
                    tint = parseHexColor(space.color) ?: PmsTheme.colors.contentSubtle,
                )
            },
            depth = depth,
            selected = current == space.id,
            expanded = if (hasChildren) space.id !in collapsed else null,
            onToggle = { collapsed = if (space.id in collapsed) collapsed - space.id else collapsed + space.id },
            onClick = { onSelect(space.id) },
        )
    }
}

@Composable
private fun TreeRow(
    name: String,
    icon: @Composable () -> Unit,
    depth: Int,
    selected: Boolean,
    /** Null when the row has no branches. */
    expanded: Boolean?,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = PmsTheme.colors
    val bar = if (colors.isDark) Brand.gradient else SolidColor(colors.contentEmphasis)
    val rotation by animateFloatAsState(if (expanded == true) 0f else -90f, Motion.fast())
    Row(
        Modifier
            .fillMaxWidth()
            .clip(PmsTheme.shapes.small)
            .background(if (selected) colors.selected else Color.Transparent)
            .drawBehind { if (selected) drawRect(bar, size = Size(3.dp.toPx(), size.height)) }
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(start = Space.XS + 20.dp * depth, end = Space.M),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (expanded != null) {
                IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                    Icon(PmsIcons.ExpandMore, null, Modifier.size(18.dp).rotate(rotation), tint = colors.contentSubtle)
                }
            }
        }
        icon()
        Spacer(Modifier.width(Space.M))
        Text(
            name,
            style = PmsTheme.type.body,
            fontWeight = if (selected) FontWeight.Bold else null,
            color = if (selected) colors.contentEmphasis else colors.content,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) Icon(PmsIcons.Check, null, Modifier.size(18.dp), tint = colors.contentEmphasis)
    }
}
