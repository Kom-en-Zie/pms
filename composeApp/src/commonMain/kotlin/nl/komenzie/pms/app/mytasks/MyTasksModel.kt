package nl.komenzie.pms.app.mytasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.MyTaskDto
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import kotlin.time.Clock

internal class MyTasksModel(
    val graph: AppGraph,
    scope: CoroutineScope,
) {
    val tasks = Resource(graph, scope, "my-tasks") { graph.api.get<List<MyTaskDto>>(ApiPaths.MY_TASKS + "?includeCompleted=true") }
    val spaces = spacesResource(graph, scope)

    init {
        scope.launch { graph.changes(EntityType.TASK, EntityType.SPACE_GRANT).collect { tasks.refresh() } }
    }

    fun setStage(
        item: MyTaskDto,
        stage: StageDto,
    ) {
        tasks.update { all ->
            all.map {
                if (it.task.id ==
                    item.task.id
                ) {
                    it.copy(
                        stage = stage,
                        task = it.task.copy(stageId = stage.id, completedAt = if (stage.category.isClosed) Clock.System.now() else null),
                    )
                } else {
                    it
                }
            }
        }
        graph.launchAttempt {
            try {
                graph.api.put<ChangeStageRequest, TaskDto>(ApiPaths.taskStage(item.task.id), ChangeStageRequest(stage.id))
            } catch (e: Exception) {
                tasks.refresh()
                throw e
            }
        }
    }

    fun toggleDone(item: MyTaskDto) {
        val target =
            if (item.task.completedAt == null) {
                item.stages.firstOrNull { it.category == StageCategory.DONE }
            } else {
                item.stages.firstOrNull { it.category == StageCategory.NOT_STARTED }
            }
        target?.let { setStage(item, it) }
    }
}
