package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.data.UserDirectory
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.chip.InputChip
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import kotlin.uuid.Uuid

/** People: a chip per person (tap to remove) and a menu to add someone. */
@Composable
internal fun UsersPropertyEditor(
    selected: List<Uuid>,
    canEdit: Boolean,
    directory: UserDirectory,
    onChange: (List<Uuid>) -> Unit,
) {
    val users by directory.users.collectAsState()
    var open by remember { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        selected.forEach { userId ->
            InputChip(
                selected = false,
                onClick = { if (canEdit) onChange(selected - userId) },
                avatar = { Avatar(directory.name(userId), 20.dp) },
                label = { Text(directory.name(userId)) },
                trailingIcon = if (canEdit) ({ Icon(PmsIcons.Close, null, Modifier.size(16.dp)) }) else null,
            )
        }
        if (canEdit) {
            Box {
                IconButton(onClick = { open = true }) { Icon(PmsIcons.Add, null) }
                DropdownMenu(open, onDismissRequest = { open = false }) {
                    users.values.filter { it.id !in selected }.sortedBy { it.displayName.lowercase() }.forEach { user ->
                        DropdownMenuItem(
                            text = { Text(user.displayName) },
                            leadingIcon = { Avatar(user.displayName, 24.dp) },
                            onClick = {
                                open = false
                                onChange(selected + user.id)
                            },
                        )
                    }
                }
            }
        }
    }
}
