package nl.komenzie.pms.app.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskPriority
import nl.komenzie.pms.shared.task.UpdateTaskRequest
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * Everything the task screen shows, with the actions on it. Quick changes apply at once. The task
 * itself lives here; its subtasks, comments, files and relations each have their own part.
 */
class TaskModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    internal val api = graph.api

    val task = Resource(graph, scope, "task:$id") { api.get<TaskDto>(ApiPaths.task(id)) }

    internal suspend fun listId(): Uuid = task.value?.listId ?: api.get<TaskDto>(ApiPaths.task(id)).listId

    val list = Resource(graph, scope, "task-list:$id") { api.get<TaskListDto>(ApiPaths.list(listId())) }
    val workflow =
        Resource(graph, scope, "task-workflow:$id") {
            api.get<WorkflowDto>(ApiPaths.workflow((list.value ?: api.get<TaskListDto>(ApiPaths.list(listId()))).workflowId))
        }
    val properties = Resource(graph, scope, "task-properties:$id") { api.get<List<EffectiveProperty>>(ApiPaths.listProperties(listId())) }
    val activity = Resource(graph, scope, "activity:$id") { api.get<List<ActivityDto>>(ApiPaths.taskActivity(id)) }

    val subtasks = TaskSubtasks(this, scope)
    val comments = TaskComments(this, scope)
    val files = TaskFiles(this, scope)
    val relations = TaskRelations(this, scope)

    /** Which sections of the task are open; lives here so it outlasts the screen showing it. */
    val sections = TaskSections()

    /** The space the task is in, once its list is loaded (for filtering live changes). */
    internal val spaceId: Uuid? get() = list.value?.spaceId

    init {
        scope.launch {
            graph.changes(EntityType.TASK) { it.entityId == id }.collect {
                task.refresh()
                files.attachments.refresh()
                activity.refresh()
            }
        }
        scope.launch {
            graph.changes(EntityType.WORKFLOW, EntityType.PROPERTY_DEFINITION, EntityType.TASK_LIST).collect {
                workflow.refresh()
                properties.refresh()
            }
        }
    }

    val stages: List<StageDto> get() = workflow.value?.stages.orEmpty()

    private fun patch(
        request: UpdateTaskRequest,
        optimistic: (TaskDto) -> TaskDto,
    ) {
        task.update(optimistic)
        graph.launchAttempt {
            try {
                task.set(api.patch<UpdateTaskRequest, TaskDto>(ApiPaths.task(id), request))
            } catch (e: Exception) {
                task.refresh()
                throw e
            }
        }
    }

    fun rename(title: String) {
        if (title.isBlank() || title == task.value?.title) return
        patch(UpdateTaskRequest(title = title)) { it.copy(title = title) }
    }

    fun setDescription(text: String) = patch(UpdateTaskRequest(description = text)) { it.copy(description = text) }

    fun setPriority(priority: TaskPriority?) = patch(UpdateTaskRequest(priority = Patch(priority))) { it.copy(priority = priority) }

    fun setDue(date: kotlinx.datetime.LocalDate?) =
        patch(
            UpdateTaskRequest(
                dueDate = Patch(date),
                dueTime =
                    if (date ==
                        null
                    ) {
                        Patch(null)
                    } else {
                        null
                    },
            ),
        ) { it.copy(dueDate = date, dueTime = if (date == null) null else it.dueTime) }

    fun archive() =
        graph.launchAttempt {
            api.patch<UpdateTaskRequest, TaskDto>(ApiPaths.task(id), UpdateTaskRequest(archived = true))
            graph.navigator.back()
        }

    fun delete() =
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.task(id))
            graph.navigator.back()
        }

    fun setStage(stage: StageDto) {
        val current = task.value ?: return
        if (current.stageId == stage.id) return
        task.update { it.copy(stageId = stage.id, completedAt = if (stage.category.isClosed) Clock.System.now() else null) }
        graph.launchAttempt {
            try {
                task.set(api.put<ChangeStageRequest, TaskDto>(ApiPaths.taskStage(id), ChangeStageRequest(stage.id)))
            } catch (e: Exception) {
                task.refresh()
                throw e
            }
        }
    }

    fun toggleAssignee(userId: Uuid) {
        val assigned = task.value?.assigneeIds?.contains(userId) == true
        task.update { it.copy(assigneeIds = if (assigned) it.assigneeIds - userId else it.assigneeIds + userId) }
        graph.launchAttempt {
            try {
                task.set(
                    if (assigned) {
                        api.deleteWithResult(
                            ApiPaths.taskAssignee(id, userId),
                        )
                    } else {
                        api.putEmpty(ApiPaths.taskAssignee(id, userId))
                    },
                )
            } catch (e: Exception) {
                task.refresh()
                throw e
            }
        }
    }

    fun toggleWatching() {
        val me = graph.me.user.id
        val watching = task.value?.watcherIds?.contains(me) == true
        task.update { it.copy(watcherIds = if (watching) it.watcherIds - me else it.watcherIds + me) }
        graph.launchAttempt {
            task.set(if (watching) api.deleteWithResult(ApiPaths.taskWatcher(id, me)) else api.putEmpty(ApiPaths.taskWatcher(id, me)))
        }
    }

    fun setProperty(
        propertyId: Uuid,
        value: PropertyValue?,
    ) {
        task.update { it.copy(properties = if (value == null) it.properties - propertyId else it.properties + (propertyId to value)) }
        graph.launchAttempt {
            try {
                task.set(
                    if (value == null) {
                        api.deleteWithResult(ApiPaths.taskPropertyValue(id, propertyId))
                    } else {
                        api.put<PropertyValue, TaskDto>(ApiPaths.taskPropertyValue(id, propertyId), value)
                    },
                )
                files.attachments.refresh()
            } catch (e: Exception) {
                task.refresh()
                throw e
            }
        }
    }

    fun openTask(taskId: Uuid) = graph.navigator.push(Route.Task(taskId))
}
