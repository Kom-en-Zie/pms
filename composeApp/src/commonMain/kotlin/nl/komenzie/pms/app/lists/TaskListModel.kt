package nl.komenzie.pms.app.lists

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.Ordering
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.UpdateTaskListRequest
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.MoveTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Loads a list with its tasks and workflow, and applies quick changes optimistically. */
class TaskListModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    val list = Resource(graph, scope, "list:$id") { graph.api.get<TaskListDto>(ApiPaths.list(id)) }
    val tasks = Resource(graph, scope, "tasks:$id") { graph.api.get<List<TaskDto>>(ApiPaths.listTasks(id)) }
    val workflow =
        Resource(graph, scope, "workflow-of:$id") {
            val workflowId = (list.value ?: graph.api.get<TaskListDto>(ApiPaths.list(id))).workflowId
            graph.api.get<WorkflowDto>(ApiPaths.workflow(workflowId))
        }
    val spaces = spacesResource(graph, scope)

    /** Tasks that exist only on this device until the server confirms them. */
    val pending = mutableStateOf(setOf<Uuid>())

    init {
        scope.launch {
            graph.changes(EntityType.TASK) { event -> event.spaceId == list.value?.spaceId }.collect { tasks.refresh() }
        }
        scope.launch {
            graph.changes(EntityType.TASK_LIST, EntityType.WORKFLOW) { it.entityId == id || it.entityType == EntityType.WORKFLOW }.collect {
                list.refresh()
                workflow.refresh()
            }
        }
    }

    val stages: List<StageDto> get() = workflow.value?.stages.orEmpty()

    fun stage(id: Uuid) = stages.firstOrNull { it.id == id }

    /** Adds a task at once; the server's copy replaces it when it arrives. */
    fun quickAdd(
        title: String,
        parent: Uuid? = null,
    ) {
        val now = Clock.System.now()
        val initial = workflow.value?.initialStage ?: return
        val temp =
            TaskDto(
                id = Uuid.random(),
                number = 0,
                listId = id,
                parentTaskId = parent,
                stageId = initial.id,
                title = title,
                position = (tasks.value.orEmpty().maxOfOrNull { it.position } ?: 0.0) + 1,
                createdAt = now,
                updatedAt = now,
            )
        tasks.update { it + temp }
        pending.value += temp.id
        graph.launchAttempt {
            try {
                val created =
                    graph.api.post<CreateTaskRequest, TaskDto>(
                        ApiPaths.listTasks(id),
                        CreateTaskRequest(title = title, parentTaskId = parent),
                    )
                tasks.update { all -> all.map { if (it.id == temp.id) created else it }.distinctBy { it.id } }
            } catch (e: Exception) {
                tasks.update { all -> all.filter { it.id != temp.id } }
                throw e
            } finally {
                pending.value -= temp.id
            }
        }
    }

    fun setStage(
        task: TaskDto,
        stage: StageDto,
    ) {
        if (task.stageId == stage.id) return
        val now = Clock.System.now()
        tasks.update { all ->
            all.map {
                if (it.id ==
                    task.id
                ) {
                    it.copy(stageId = stage.id, completedAt = if (stage.category.isClosed) now else null)
                } else {
                    it
                }
            }
        }
        graph.launchAttempt {
            try {
                val updated = graph.api.put<ChangeStageRequest, TaskDto>(ApiPaths.taskStage(task.id), ChangeStageRequest(stage.id))
                tasks.update { all -> all.map { if (it.id == task.id) updated else it } }
            } catch (e: Exception) {
                tasks.refresh()
                throw e
            }
        }
    }

    /**
     * Moves a task to [stage] and places it among its siblings ([placement]; null keeps its place), as
     * when it is dropped on the board. Shown at once; the server's copy replaces it when it arrives.
     */
    fun move(
        task: TaskDto,
        stage: StageDto,
        placement: Placement?,
    ) {
        val now = Clock.System.now()
        val stageChanged = stage.id != task.stageId
        tasks.update { all ->
            val siblings = all.filter { it.parentTaskId == task.parentTaskId && it.id != task.id }
            val ordering = placement?.let { Ordering.place(siblings.map { it.id to it.position }, it) }
            all.map {
                when {
                    it.id == task.id -> {
                        it.copy(
                            stageId = stage.id,
                            completedAt =
                                if (!stageChanged) {
                                    it.completedAt
                                } else if (stage.category.isClosed) {
                                    now
                                } else {
                                    null
                                },
                            position = ordering?.position ?: it.position,
                        )
                    }

                    else -> {
                        ordering?.renumbered?.get(it.id)?.let { position -> it.copy(position = position) } ?: it
                    }
                }
            }
        }
        graph.launchAttempt {
            try {
                val request = MoveTaskRequest(stageId = stage.id.takeIf { stageChanged }, placement = placement)
                val updated = graph.api.post<MoveTaskRequest, TaskDto>(ApiPaths.taskMove(task.id), request)
                tasks.update { all -> all.map { if (it.id == task.id) updated else it } }
            } catch (e: Exception) {
                tasks.refresh()
                throw e
            }
        }
    }

    /** Ticks a task off (first DONE stage) or reopens it (initial stage). */
    fun toggleDone(task: TaskDto) {
        val target =
            if (task.completedAt == null) {
                stages.firstOrNull { it.category == StageCategory.DONE }
            } else {
                workflow.value?.initialStage
            }
        target?.let { setStage(task, it) }
    }

    fun update(request: UpdateTaskListRequest) =
        graph.launchAttempt {
            list.set(graph.api.patch<UpdateTaskListRequest, TaskListDto>(ApiPaths.list(id), request))
        }

    fun delete() =
        graph.launchAttempt {
            graph.api.call("DELETE", ApiPaths.list(id))
            graph.navigator.leave(Route.TaskList(id))
        }
}
