package nl.komenzie.pms.app.spaces

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.SpaceDto

/** All spaces the user can see; shared by the spaces screens through the cache. */
fun spacesResource(
    graph: AppGraph,
    scope: CoroutineScope,
): Resource<List<SpaceDto>> =
    Resource(graph, scope, "spaces") { graph.api.get<List<SpaceDto>>(ApiPaths.SPACES) }.also { resource ->
        scope.launch { graph.changes(EntityType.SPACE, EntityType.SPACE_GRANT).collect { resource.refresh() } }
    }
