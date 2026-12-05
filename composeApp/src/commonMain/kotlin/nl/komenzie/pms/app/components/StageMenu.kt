package nl.komenzie.pms.app.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.stageColor
import nl.komenzie.pms.shared.workflow.StageDto

/** The stage chip; tapping it offers the other stages. */
@Composable
fun StageMenu(
    stage: StageDto?,
    stages: List<StageDto>,
    enabled: Boolean,
    onSelect: (StageDto) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        StageChip(stage, onClick = if (enabled) ({ open = true }) else null)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            stages.filter { it.id != stage?.id }.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(option.color, option.category))) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
