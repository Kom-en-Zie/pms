package nl.komenzie.pms.app.spaces

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.list.CreateTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto
import kotlin.uuid.Uuid

/** A space with the lists of it and its sub-spaces (of all spaces for the global space), per space in tree order. */
internal class SpaceModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    val spaces = spacesResource(graph, scope)
    val lists =
        Resource(graph, scope, "tree-lists:$id") {
            val tree = SpaceIndex(graph.api.get<List<SpaceDto>>(ApiPaths.SPACES)).subtree(id)
            coroutineScope {
                tree
                    .map { space ->
                        async {
                            space.id to
                                graph.api.get<List<TaskListDto>>(ApiPaths.spaceLists(space.id) + "?includeTemplates=true")
                        }
                    }.awaitAll()
                    .toMap()
            }
        }

    init {
        scope.launch { graph.changes(EntityType.TASK_LIST, EntityType.SPACE).collect { lists.refresh() } }
    }

    fun createSpace(name: String) =
        graph.launchAttempt {
            val created = graph.api.post<CreateSpaceRequest, SpaceDto>(ApiPaths.SPACES, CreateSpaceRequest(id, name))
            spaces.refresh()
            graph.navigator.selectSpace(created.id, Tab.HOME)
        }

    fun createList(request: CreateTaskListRequest) =
        graph.launchAttempt {
            val created = graph.api.post<CreateTaskListRequest, TaskListDto>(ApiPaths.spaceLists(id), request)
            lists.refresh()
            graph.navigator.push(Route.TaskList(created.id))
        }
}

internal fun TaskListDto.isOpen(kind: TaskListKind) = this.kind == kind && archivedAt == null && !isTemplate && !status.isClosed
