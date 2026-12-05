package nl.komenzie.pms.app.manage.access

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.access.CreateGrantRequest
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.SpaceAccessDto
import nl.komenzie.pms.shared.access.SpaceGrantDto
import nl.komenzie.pms.shared.access.UpdateGrantRequest
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.live.EntityType
import kotlin.uuid.Uuid

/** Who has access to a space: grants to people and groups. */
internal class AccessModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val access = Resource(graph, scope, "grants:$id") { api.get<SpaceAccessDto>(ApiPaths.spaceGrants(id)) }
    val groups = Resource(graph, scope, "groups") { api.get<List<DirectoryGroupDto>>(ApiPaths.DIRECTORY_GROUPS) }

    init {
        scope.launch { graph.changes(EntityType.SPACE_GRANT, EntityType.DIRECTORY_GROUP).collect { access.refresh() } }
    }

    fun grant(
        principal: Principal,
        level: PermissionLevel,
    ) = graph.launchAttempt {
        api.post<CreateGrantRequest, SpaceGrantDto>(ApiPaths.spaceGrants(id), CreateGrantRequest(principal, level))
        access.refresh()
    }

    fun changeGrant(
        grant: SpaceGrantDto,
        level: PermissionLevel,
    ) {
        access.update { a -> a.copy(grants = a.grants.map { if (it.id == grant.id) it.copy(level = level) else it }) }
        graph.launchAttempt { api.patch<UpdateGrantRequest, SpaceGrantDto>(ApiPaths.spaceGrant(id, grant.id), UpdateGrantRequest(level)) }
    }

    fun removeGrant(grant: SpaceGrantDto) {
        access.update { a -> a.copy(grants = a.grants.filter { it.id != grant.id }) }
        graph.launchAttempt { api.call("DELETE", ApiPaths.spaceGrant(id, grant.id)) }
    }
}
