package nl.komenzie.pms.app.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.access.PermissionLevel

/** What the reader may do with the task: their permission on its space, once both are loaded. */
@Composable
internal fun rememberTaskPermission(model: TaskModel): PermissionLevel? {
    val spaces = rememberModel { spacesResource(model.graph, it) }
    val list by model.list.state.collectAsState()
    val spaceList by spaces.state.collectAsState()
    return spaceList.valueOrNull?.firstOrNull { it.id == list.valueOrNull?.spaceId }?.myPermission
}
