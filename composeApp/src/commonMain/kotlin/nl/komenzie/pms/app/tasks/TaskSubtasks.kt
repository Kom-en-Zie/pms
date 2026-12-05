package nl.komenzie.pms.app.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import kotlin.time.Clock

/** A task's subtasks: added from the task screen and ticked off in place. */
class TaskSubtasks(
    private val model: TaskModel,
    scope: CoroutineScope,
) {
    private val graph = model.graph
    private val api = model.api

    val items =
        Resource(graph, scope, "subtasks:${model.id}") {
            api.get<List<TaskDto>>(ApiPaths.listTasks(model.listId())).filter { it.parentTaskId == model.id }
        }

    init {
        scope.launch {
            graph
                .changes(
                    EntityType.TASK,
                ) { it.entityId != model.id && it.spaceId == model.spaceId }
                .collect { items.refresh() }
        }
    }

    fun add(title: String) =
        graph.launchAttempt {
            val created =
                api.post<CreateTaskRequest, TaskDto>(
                    ApiPaths.listTasks(model.listId()),
                    CreateTaskRequest(title = title, parentTaskId = model.id),
                )
            items.update { it + created }
        }

    /** Done when open, back to the first stage when done. */
    fun toggle(sub: TaskDto) {
        val target =
            if (sub.completedAt ==
                null
            ) {
                model.stages.firstOrNull { it.category == StageCategory.DONE }
            } else {
                model.workflow.value?.initialStage
            }
        target ?: return
        items.update { all ->
            all.map {
                if (it.id ==
                    sub.id
                ) {
                    it.copy(stageId = target.id, completedAt = if (target.category.isClosed) Clock.System.now() else null)
                } else {
                    it
                }
            }
        }
        graph.launchAttempt {
            val updated = api.put<ChangeStageRequest, TaskDto>(ApiPaths.taskStage(sub.id), ChangeStageRequest(target.id))
            items.update { all -> all.map { if (it.id == sub.id) updated else it } }
        }
    }
}
