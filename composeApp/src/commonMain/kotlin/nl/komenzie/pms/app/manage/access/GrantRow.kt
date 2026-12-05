package nl.komenzie.pms.app.manage.access

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_remove
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.SpaceGrantDto
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun GrantRow(
    grant: SpaceGrantDto,
    model: AccessModel,
    editable: Boolean,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val name = principalName(grant, model)
    Row(modifier.widthIn(max = ReadableWidth).fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (grant.principal is Principal.User) Avatar(name, 32.dp) else Icon(PmsIcons.Group, null, Modifier.size(32.dp))
        Spacer(Modifier.width(12.dp))
        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box {
            TextButton(onClick = { menu = true }, enabled = editable) { Text(levelLabel(grant.level)) }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                PermissionLevel.entries.forEach { level ->
                    DropdownMenuItem(text = { Text(levelLabel(level)) }, onClick = {
                        menu = false
                        model.changeGrant(grant, level)
                    })
                }
                DropdownMenuItem(text = {
                    Text(
                        stringResource(Res.string.action_remove),
                        color = PmsTheme.colors.error,
                    )
                }, onClick = {
                    menu = false
                    model.removeGrant(grant)
                })
            }
        }
    }
}
