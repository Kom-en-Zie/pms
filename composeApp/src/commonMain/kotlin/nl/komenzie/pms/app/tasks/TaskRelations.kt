package nl.komenzie.pms.app.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.link.CreateExternalLinkRequest
import nl.komenzie.pms.shared.link.ExternalLinkDto
import nl.komenzie.pms.shared.link.ExternalLinkProvider
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.CreateRelationRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.task.TaskRelationType
import kotlin.uuid.Uuid

/** What a task is connected to: other tasks (by number) and links to the web. */
class TaskRelations(
    private val model: TaskModel,
    scope: CoroutineScope,
) {
    private val graph = model.graph
    private val api = model.api
    private val id = model.id

    val items = Resource(graph, scope, "relations:$id") { api.get<List<TaskRelationDto>>(ApiPaths.taskRelations(id)) }
    val links = Resource(graph, scope, "links:$id") { api.get<List<ExternalLinkDto>>(ApiPaths.taskLinks(id)) }

    /** The tasks on the other end of the relations, for their number and title. */
    val related =
        Resource(graph, scope, "related:$id") {
            api
                .get<List<TaskRelationDto>>(ApiPaths.taskRelations(id))
                .map { if (it.fromTaskId == id) it.toTaskId else it.fromTaskId }
                .distinct()
                .mapNotNull { other -> runCatching { api.get<TaskDto>(ApiPaths.task(other)) }.getOrNull() }
                .associateBy { it.id }
        }

    init {
        scope.launch {
            graph.changes(EntityType.TASK_RELATION, EntityType.EXTERNAL_LINK) { it.spaceId == model.spaceId }.collect {
                items.refresh()
                related.refresh()
                links.refresh()
            }
        }
    }

    fun add(
        number: Long,
        type: TaskRelationType,
    ) = graph.launchAttempt {
        val other = api.get<TaskDto>(ApiPaths.taskByNumber(number))
        val created = api.post<CreateRelationRequest, TaskRelationDto>(ApiPaths.taskRelations(id), CreateRelationRequest(other.id, type))
        items.update { it + created }
        related.update { it + (other.id to other) }
    }

    fun delete(relationId: Uuid) {
        items.update { all -> all.filter { it.id != relationId } }
        graph.launchAttempt { api.call("DELETE", ApiPaths.taskRelation(id, relationId)) }
    }

    fun addLink(url: String) =
        graph.launchAttempt {
            val created =
                api.post<CreateExternalLinkRequest, ExternalLinkDto>(
                    ApiPaths.taskLinks(id),
                    CreateExternalLinkRequest(
                        ExternalLinkProvider.WEB,
                        "WEBSITE",
                        url = url,
                        title = url.removePrefix("https://").removePrefix("http://").take(80),
                    ),
                )
            links.update { it + created }
        }

    fun deleteLink(linkId: Uuid) {
        links.update { all -> all.filter { it.id != linkId } }
        graph.launchAttempt { api.call("DELETE", ApiPaths.link(linkId)) }
    }
}
