package nl.komenzie.pms.app.spaces.home

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_more
import nl.komenzie.pms.app.resources.space_new
import nl.komenzie.pms.app.resources.space_new_sub
import org.jetbrains.compose.resources.stringResource

/** The home page's menu: a new space (in Kom en Zie) or sub-space. */
@Composable
internal fun SpaceHomeMenu(
    global: Boolean,
    onNewSpace: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, stringResource(Res.string.action_more)) }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (global) Res.string.space_new else Res.string.space_new_sub)) },
                onClick = {
                    menu = false
                    onNewSpace()
                },
                leadingIcon = { Icon(PmsIcons.Folder, null) },
            )
        }
    }
}
