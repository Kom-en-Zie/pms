package nl.komenzie.pms.app.people

import kotlinx.coroutines.CoroutineScope
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.user.UserProfileDto
import kotlin.uuid.Uuid

/** Someone's profile; once loaded, it shows at once the next time while it refreshes. */
internal fun profileResource(
    graph: AppGraph,
    scope: CoroutineScope,
    id: Uuid,
) = Resource(graph, scope, "profile:$id") { graph.api.get<UserProfileDto>(ApiPaths.user(id)) }
