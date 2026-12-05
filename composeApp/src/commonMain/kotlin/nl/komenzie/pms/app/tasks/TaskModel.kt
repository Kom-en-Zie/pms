package nl.komenzie.pms.app.tasks

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_undo
import nl.komenzie.pms.app.resources.attachment_deleted
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.CreateCommentRequest
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import nl.komenzie.pms.shared.link.CreateExternalLinkRequest
import nl.komenzie.pms.shared.link.ExternalLinkDto
import nl.komenzie.pms.shared.link.ExternalLinkProvider
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.CreateRelationRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskPriority
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.task.TaskRelationType
import nl.komenzie.pms.shared.task.UpdateTaskRequest
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Everything the task screen shows, with the actions on it. Quick changes apply at once. */
class TaskModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api

    val task = Resource(graph, scope, "task:$id") { api.get<TaskDto>(ApiPaths.task(id)) }

    private suspend fun listId(): Uuid = task.value?.listId ?: api.get<TaskDto>(ApiPaths.task(id)).listId

    val list = Resource(graph, scope, "task-list:$id") { api.get<TaskListDto>(ApiPaths.list(listId())) }
    val workflow =
        Resource(graph, scope, "task-workflow:$id") {
            api.get<WorkflowDto>(ApiPaths.workflow((list.value ?: api.get<TaskListDto>(ApiPaths.list(listId()))).workflowId))
        }
    val properties = Resource(graph, scope, "task-properties:$id") { api.get<List<EffectiveProperty>>(ApiPaths.listProperties(listId())) }
    val subtasks =
        Resource(graph, scope, "subtasks:$id") {
            api.get<List<TaskDto>>(ApiPaths.listTasks(listId())).filter {
                it.parentTaskId ==
                    id
            }
        }
    val comments = Resource(graph, scope, "comments:$id") { api.get<List<CommentDto>>(ApiPaths.taskComments(id)) }
    val attachments = Resource(graph, scope, "attachments:$id") { api.get<List<TaskAttachmentDto>>(ApiPaths.taskAttachments(id)) }
    val relations = Resource(graph, scope, "relations:$id") { api.get<List<TaskRelationDto>>(ApiPaths.taskRelations(id)) }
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
    val mentionable = Resource(graph, scope, "mentionable:$id") { api.get<List<UserDto>>(ApiPaths.taskMentionable(id)) }
    val activity = Resource(graph, scope, "activity:$id") { api.get<List<ActivityDto>>(ApiPaths.taskActivity(id)) }

    init {
        val space = { list.value?.spaceId }
        scope.launch {
            graph.changes(EntityType.TASK) { it.entityId == id }.collect {
                task.refresh()
                attachments.refresh()
                activity.refresh()
            }
        }
        scope.launch { graph.changes(EntityType.TASK) { it.entityId != id && it.spaceId == space() }.collect { subtasks.refresh() } }
        scope.launch {
            graph.changes(EntityType.COMMENT, EntityType.ATTACHMENT) { it.spaceId == space() }.collect {
                comments.refresh()
                attachments.refresh()
            }
        }
        scope.launch {
            graph.changes(EntityType.TASK_RELATION, EntityType.EXTERNAL_LINK) { it.spaceId == space() }.collect {
                relations.refresh()
                related.refresh()
                links.refresh()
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

    /** Uploads in progress, shown as a progress bar where the files go. */
    val uploading = androidx.compose.runtime.mutableIntStateOf(0)

    private suspend fun <T> withUpload(block: suspend () -> T): T {
        uploading.intValue++
        try {
            return block()
        } finally {
            uploading.intValue--
        }
    }

    // --- Core fields -------------------------------------------------------------------------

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
                attachments.refresh()
            } catch (e: Exception) {
                task.refresh()
                throw e
            }
        }
    }

    // --- Subtasks ----------------------------------------------------------------------------

    fun addSubtask(title: String) =
        graph.launchAttempt {
            val created =
                api.post<CreateTaskRequest, TaskDto>(
                    ApiPaths.listTasks(listId()),
                    CreateTaskRequest(title = title, parentTaskId = id),
                )
            subtasks.update { it + created }
        }

    fun toggleSubtask(sub: TaskDto) {
        val target = if (sub.completedAt == null) stages.firstOrNull { it.category == StageCategory.DONE } else workflow.value?.initialStage
        target ?: return
        subtasks.update { all ->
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
            subtasks.update { all -> all.map { if (it.id == sub.id) updated else it } }
        }
    }

    fun openTask(taskId: Uuid) = graph.navigator.push(Route.Task(taskId))

    // --- Comments ----------------------------------------------------------------------------

    fun comment(
        body: String,
        replyTo: Uuid?,
    ) = graph.launchAttempt {
        val created = api.post<CreateCommentRequest, CommentDto>(ApiPaths.taskComments(id), CreateCommentRequest(body, replyTo))
        comments.update { it + created }
        attachments.refresh()
    }

    fun editComment(
        commentId: Uuid,
        body: String,
    ) = graph.launchAttempt {
        val updated = api.patch<UpdateCommentRequest, CommentDto>(ApiPaths.comment(commentId), UpdateCommentRequest(body))
        comments.update { all -> all.map { if (it.id == commentId) updated else it } }
    }

    fun deleteComment(commentId: Uuid) =
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.comment(commentId))
            comments.refresh()
            attachments.refresh()
        }

    // --- Files -------------------------------------------------------------------------------

    fun openAttachment(attachmentId: Uuid) = graph.platform.openInNewTab(api.contentUrl(attachmentId))

    /** Uploads into the attachments section. */
    fun upload() =
        graph.launchAttempt {
            val files = graph.platform.pickFiles()
            if (files.isEmpty()) return@launchAttempt
            withUpload { files.forEach { api.upload(ApiPaths.taskAttachments(id), it) } }
            attachments.refresh()
        }

    /** Uploads a file and returns the AsciiDoc that references it (for comments and descriptions). */
    suspend fun uploadForText(): String? {
        val file = graph.platform.pickFiles().firstOrNull() ?: return null
        val spaceId = list.value?.spaceId ?: return null
        val uploaded = withUpload { api.upload(ApiPaths.spaceAttachments(spaceId), file) }
        return if (uploaded.contentType.startsWith("image/")) {
            "\n" + AttachmentReferences.imageMacro(uploaded.id, uploaded.fileName) + "\n"
        } else {
            AttachmentReferences.linkMacro(uploaded.id, uploaded.fileName)
        }
    }

    /** Uploads files for an ATTACHMENTS property. */
    fun uploadToProperty(
        propertyId: Uuid,
        current: List<Uuid>,
    ) = graph.launchAttempt {
        val spaceId = list.value?.spaceId ?: return@launchAttempt
        val files = graph.platform.pickFiles()
        if (files.isEmpty()) return@launchAttempt
        val uploaded: List<AttachmentDto> = withUpload { files.map { api.upload(ApiPaths.spaceAttachments(spaceId), it) } }
        setProperty(propertyId, PropertyValue.Attachments(current + uploaded.map { it.id }))
    }

    /** Hides the file everywhere, with an undo that restores it. */
    fun deleteAttachment(attachmentId: Uuid) {
        attachments.update { all -> all.filter { it.attachment.id != attachmentId } }
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.attachment(attachmentId))
            graph.messages.show(getString(Res.string.attachment_deleted), getString(Res.string.action_undo)) {
                graph.launchAttempt {
                    api.post<Unit?, AttachmentDto>(ApiPaths.attachmentRestore(attachmentId), null)
                    attachments.refresh()
                }
            }
        }
    }

    fun deletePermanently(attachmentId: Uuid) {
        attachments.update { all -> all.filter { it.attachment.id != attachmentId } }
        graph.launchAttempt {
            try {
                api.call("DELETE", ApiPaths.attachmentPermanently(attachmentId))
            } finally {
                attachments.refresh()
            }
        }
    }

    // --- Relations and links -----------------------------------------------------------------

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

    fun addRelation(
        number: Long,
        type: TaskRelationType,
    ) = graph.launchAttempt {
        val other = api.get<TaskDto>(ApiPaths.taskByNumber(number))
        val created = api.post<CreateRelationRequest, TaskRelationDto>(ApiPaths.taskRelations(id), CreateRelationRequest(other.id, type))
        relations.update { it + created }
        related.update { it + (other.id to other) }
    }

    fun deleteRelation(relationId: Uuid) {
        relations.update { all -> all.filter { it.id != relationId } }
        graph.launchAttempt { api.call("DELETE", ApiPaths.taskRelation(id, relationId)) }
    }
}
