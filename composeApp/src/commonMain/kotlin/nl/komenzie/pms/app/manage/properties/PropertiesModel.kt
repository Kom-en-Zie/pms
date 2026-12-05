package nl.komenzie.pms.app.manage.properties

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.CreateOptionRequest
import nl.komenzie.pms.shared.property.CreatePropertyRequest
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.UpdatePropertyRequest
import kotlin.uuid.Uuid

/** The properties a space defines, with their options. */
internal class PropertiesModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val properties =
        Resource(graph, scope, "properties:$id") {
            api.get<List<PropertyDefinitionDto>>(ApiPaths.spaceProperties(id) + "?includeArchived=true")
        }

    init {
        scope.launch { graph.changes(EntityType.PROPERTY_DEFINITION).collect { properties.refresh() } }
    }

    fun createProperty(request: CreatePropertyRequest) =
        graph.launchAttempt {
            val created = api.post<CreatePropertyRequest, PropertyDefinitionDto>(ApiPaths.spaceProperties(id), request)
            properties.update { it + created }
        }

    fun updateProperty(
        property: PropertyDefinitionDto,
        request: UpdatePropertyRequest,
    ) = graph.launchAttempt {
        val updated = api.patch<UpdatePropertyRequest, PropertyDefinitionDto>(ApiPaths.property(property.id), request)
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }

    fun addOption(
        property: PropertyDefinitionDto,
        label: String,
    ) = graph.launchAttempt {
        val updated =
            api.post<CreateOptionRequest, PropertyDefinitionDto>(
                ApiPaths.propertyOptions(property.id),
                CreateOptionRequest(label),
            )
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }

    fun deleteOption(
        property: PropertyDefinitionDto,
        optionId: Uuid,
    ) = graph.launchAttempt {
        val updated = api.deleteWithResult<PropertyDefinitionDto>(ApiPaths.propertyOption(property.id, optionId))
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }
}
