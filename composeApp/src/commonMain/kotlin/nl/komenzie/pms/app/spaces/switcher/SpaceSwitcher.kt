package nl.komenzie.pms.app.spaces.switcher

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.SidePanel
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.app_name
import nl.komenzie.pms.app.resources.org_name
import nl.komenzie.pms.app.resources.space_switch
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceDto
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
