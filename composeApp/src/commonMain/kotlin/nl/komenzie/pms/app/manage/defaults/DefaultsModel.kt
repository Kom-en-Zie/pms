package nl.komenzie.pms.app.manage.defaults

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.SpaceSettingsDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import kotlin.uuid.Uuid

/** A space's defaults (settings that sub-spaces inherit), such as the default workflow. */
internal class DefaultsModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
    /** The workflows to choose the default from. */
    val workflows: Resource<List<WorkflowDto>>,
) {
    private val api = graph.api
    val settings = Resource(graph, scope, "settings:$id") { api.get<SpaceSettingsDto>(ApiPaths.spaceSettings(id)) }

    init {
        scope.launch { graph.changes(EntityType.SPACE_SETTING).collect { settings.refresh() } }
    }

    fun putSetting(
        key: String,
        value: JsonElement,
    ) = graph.launchAttempt { settings.set(api.put<JsonElement, SpaceSettingsDto>(ApiPaths.spaceSetting(id, key), value)) }

    fun resetSetting(key: String) =
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.spaceSetting(id, key))
            settings.refresh()
        }
}
