package nl.komenzie.pms.app.manage

import kotlinx.coroutines.CoroutineScope
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.manage.access.AccessModel
import nl.komenzie.pms.app.manage.defaults.DefaultsModel
import nl.komenzie.pms.app.manage.files.DeletedFilesModel
import nl.komenzie.pms.app.manage.properties.PropertiesModel
import nl.komenzie.pms.app.manage.workflows.WorkflowsModel
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.UpdateSpaceRequest
import kotlin.uuid.Uuid

/** The settings of one space: the space itself here, each tab's data and actions in its own part. */
internal class ManageModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val spaces = spacesResource(graph, scope)
    val access = AccessModel(graph, id, scope)
    val workflows = WorkflowsModel(graph, id, scope)
    val properties = PropertiesModel(graph, id, scope)
    val defaults = DefaultsModel(graph, id, scope, workflows.workflows)
    val files = DeletedFilesModel(graph, id, scope)

    fun updateSpace(request: UpdateSpaceRequest) =
        graph.launchAttempt {
            api.patch<UpdateSpaceRequest, SpaceDto>(ApiPaths.space(id), request)
            spaces.refresh()
        }

    fun deleteSpace() =
        graph.launchAttempt {
            val parent = spaces.value?.firstOrNull { it.id == id }?.parentId ?: WellKnownIds.GLOBAL_SPACE
            api.call("DELETE", ApiPaths.space(id))
            spaces.refresh()
            graph.navigator.selectSpace(parent, Tab.HOME)
        }
}
