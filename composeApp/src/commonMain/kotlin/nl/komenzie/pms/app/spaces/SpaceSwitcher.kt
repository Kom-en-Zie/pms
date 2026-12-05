package nl.komenzie.pms.app.spaces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.komenzie.pms.app.designsystem.Brand
import nl.komenzie.pms.app.designsystem.DropdownMenu
import nl.komenzie.pms.app.designsystem.Icon
import nl.komenzie.pms.app.designsystem.IconButton
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.SidePanel
import nl.komenzie.pms.app.designsystem.Space
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.gradientContent
import nl.komenzie.pms.app.designsystem.parseHexColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.app_name
import nl.komenzie.pms.app.resources.org_name
import nl.komenzie.pms.app.resources.space_switch
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** The name shown for a space: "Kom en Zie" for the global space. */
@Composable
fun spaceName(
    spaces: List<SpaceDto>,
    id: Uuid,
): String =
    if (id == WellKnownIds.GLOBAL_SPACE) {
        stringResource(Res.string.org_name)
    } else {
        spaces.firstOrNull { it.id == id }?.name ?: ""
    }

/**
 * "PMS | space" in the navigation bar: picks the space everything is shown for. Opens the tree
 * of spaces in a dropdown on wide screens, and in a full-screen modal on phones.
 */
@Composable
fun SpaceSwitcher(
    spaces: List<SpaceDto>,
    current: Uuid,
    modal: Boolean,
    onSelect: (Uuid) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PmsTheme.colors
    var open by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 180f else 0f, Motion.fast())
    val select = { id: Uuid ->
        open = false
        onSelect(id)
    }
    Box(modifier) {
        Row(
            Modifier
                .fillMaxHeight()
                .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.space_switch)) { open = !open }
                .padding(horizontal = Space.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(Res.string.app_name), style = PmsTheme.type.heading, modifier = Modifier.gradientContent())
            Box(
                Modifier
                    .padding(horizontal = Space.M)
                    .width(1.dp)
                    .height(24.dp)
                    .background(colors.inverseBorder),
            )
            Text(
                spaceName(spaces, current),
                style = PmsTheme.type.button,
                color = colors.inverseContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = if (modal) 160.dp else 240.dp),
            )
            Spacer(Modifier.width(Space.XS))
            Icon(PmsIcons.ExpandMore, null, Modifier.size(20.dp).rotate(rotation), tint = colors.inverseSubtle)
        }
        if (modal) {
            if (open) {
                Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                    SidePanel(stringResource(Res.string.space_switch), onClose = { open = false }, modifier = Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Space.S)) {
                            SpaceTree(spaces, current, select)
                        }
                    }
                }
            }
        } else {
            DropdownMenu(open, onDismissRequest = { open = false }) {
                Column(Modifier.widthIn(min = 300.dp)) { SpaceTree(spaces, current, select) }
            }
        }
    }
}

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
