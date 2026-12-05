package nl.komenzie.pms.app.spaces.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.layout.isWide
import nl.komenzie.pms.app.spaces.SpaceIndex
import nl.komenzie.pms.app.spaces.isOpen
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.space.SpaceDto
import kotlin.uuid.Uuid

/** The spaces below this one as tiles, with how many sections and projects each holds (sub-spaces included). */
@Composable
internal fun SubSpaceTiles(
    subSpaces: List<SpaceDto>,
    index: SpaceIndex,
    listsBySpace: Map<Uuid, List<TaskListDto>>,
    onOpen: (Uuid) -> Unit,
) {
    val wide = isWide()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        subSpaces.forEach { sub ->
            val inside = index.subtree(sub.id).flatMap { listsBySpace[it.id].orEmpty() }
            SpaceTile(
                sub,
                sections = inside.count { it.isOpen(TaskListKind.SECTION) },
                projects = inside.count { it.isOpen(TaskListKind.PROJECT) },
                modifier = if (wide) Modifier.width(280.dp) else Modifier.fillMaxWidth(),
            ) { onOpen(sub.id) }
        }
    }
}
