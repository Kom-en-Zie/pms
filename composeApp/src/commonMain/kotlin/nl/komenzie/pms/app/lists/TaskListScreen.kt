package nl.komenzie.pms.app.lists

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.AvatarStack
import nl.komenzie.pms.app.designsystem.ConfirmDialog
import nl.komenzie.pms.app.designsystem.DueDate
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTopBar
import nl.komenzie.pms.app.designsystem.PriorityFlag
import nl.komenzie.pms.app.designsystem.StageChip
import nl.komenzie.pms.app.designsystem.formatDate
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.onEscape
import nl.komenzie.pms.app.designsystem.stageColor
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_rename
import nl.komenzie.pms.app.resources.list_archive
import nl.komenzie.pms.app.resources.list_completed_count
import nl.komenzie.pms.app.resources.list_delete
import nl.komenzie.pms.app.resources.list_delete_confirm
import nl.komenzie.pms.app.resources.list_empty
import nl.komenzie.pms.app.resources.list_hide_completed
import nl.komenzie.pms.app.resources.list_no_tasks_in_stage
import nl.komenzie.pms.app.resources.list_set_status
import nl.komenzie.pms.app.resources.list_show_completed
import nl.komenzie.pms.app.resources.list_status_ACTIVE
import nl.komenzie.pms.app.resources.list_status_CANCELLED
import nl.komenzie.pms.app.resources.list_status_COMPLETED
import nl.komenzie.pms.app.resources.list_status_ON_HOLD
import nl.komenzie.pms.app.resources.list_view_board
import nl.komenzie.pms.app.resources.list_view_list
import nl.komenzie.pms.app.resources.task_quick_add
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.NameDialog
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import nl.komenzie.pms.shared.list.UpdateTaskListRequest
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import org.jetbrains.compose.resources.stringResource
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
            graph.navigator.back()
        }
}

@Composable
fun TaskListScreen(
    id: Uuid,
    selectedTask: Uuid?,
) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { TaskListModel(graph, id, it) }
    val list by model.list.state.collectAsState()
    val tasks by model.tasks.state.collectAsState()
    val workflow by model.workflow.state.collectAsState()
    val spaces by model.spaces.state.collectAsState()
    val pending by model.pending
    var board by rememberSaveable(id) { mutableStateOf(false) }
    var showCompleted by rememberSaveable(id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val current = list.valueOrNull
    val level = spaces.valueOrNull?.firstOrNull { it.id == current?.spaceId }?.myPermission
    val canEdit = level?.includes(PermissionLevel.EDIT) == true

    fun open(task: TaskDto) {
        if (task.id in pending) return
        val nav = graph.navigator
        if (nav.current is Route.Task) nav.replace(Route.Task(task.id)) else nav.push(Route.Task(task.id))
    }

    Scaffold(
        topBar = {
            PmsTopBar(
                title = current?.name ?: "",
                subtitle = current?.let { listSubtitle(it) },
                onBack = graph.navigator::back,
            ) {
                IconButton(onClick = { board = !board }) {
                    Icon(
                        if (board) PmsIcons.ListView else PmsIcons.Board,
                        stringResource(if (board) Res.string.list_view_list else Res.string.list_view_board),
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(if (showCompleted) Res.string.list_hide_completed else Res.string.list_show_completed),
                                )
                            },
                            onClick = {
                                showCompleted = !showCompleted
                                menu = false
                            },
                        )
                        if (canEdit && current != null) {
                            if (current.kind == TaskListKind.PROJECT) {
                                TaskListStatus.entries.filter { it != current.status }.forEach { status ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.list_set_status, statusLabel(status))) },
                                        onClick = {
                                            menu = false
                                            model.update(UpdateTaskListRequest(status = status))
                                        },
                                    )
                                }
                            }
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.action_rename),
                                )
                            }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = {
                                menu = false
                                renaming = true
                            })
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.list_archive),
                                )
                            }, leadingIcon = { Icon(PmsIcons.Archive, null) }, onClick = {
                                menu = false
                                model.update(UpdateTaskListRequest(archived = true))
                                graph.navigator.back()
                            })
                        }
                        if (level == PermissionLevel.MANAGE) {
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.list_delete),
                                )
                            }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = {
                                menu = false
                                deleting = true
                            })
                        }
                    }
                }
            }
        },
    ) { padding ->
        LoadContent(tasks, model.tasks::refresh, Modifier.padding(padding)) { all ->
            val stages = workflow.valueOrNull?.stages.orEmpty()
            if (board) {
                Board(
                    all.filter { it.parentTaskId == null && it.archivedAt == null },
                    stages,
                    selectedTask,
                    pending,
                    canEdit,
                    model,
                    ::open,
                )
            } else {
                TaskRows(all, stages, selectedTask, pending, canEdit, showCompleted, { showCompleted = it }, model, ::open)
            }
        }
    }
    if (renaming && current != null) {
        NameDialog(stringResource(Res.string.action_rename), current.name, onDismiss = {
            renaming = false
        }) { model.update(UpdateTaskListRequest(name = it)) }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(Res.string.list_delete),
            stringResource(Res.string.list_delete_confirm),
            stringResource(Res.string.action_delete),
            onConfirm = model::delete,
            onDismiss = { deleting = false },
        )
    }
}

@Composable
private fun listSubtitle(list: TaskListDto): String? =
    listOfNotNull(
        listOfNotNull(list.startDate, list.endDate).map { formatDate(it) }.joinToString(" – ").takeIf { it.isNotEmpty() },
        list.status.takeIf { list.kind == TaskListKind.PROJECT && it != TaskListStatus.ACTIVE }?.let { statusLabel(it) },
    ).joinToString(" · ").takeIf { it.isNotEmpty() }

@Composable
fun statusLabel(status: TaskListStatus): String =
    stringResource(
        when (status) {
            TaskListStatus.ACTIVE -> Res.string.list_status_ACTIVE
            TaskListStatus.ON_HOLD -> Res.string.list_status_ON_HOLD
            TaskListStatus.COMPLETED -> Res.string.list_status_COMPLETED
            TaskListStatus.CANCELLED -> Res.string.list_status_CANCELLED
        },
    )

@Composable
private fun TaskRows(
    all: List<TaskDto>,
    stages: List<StageDto>,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    showCompleted: Boolean,
    setShowCompleted: (Boolean) -> Unit,
    model: TaskListModel,
    open: (TaskDto) -> Unit,
) {
    val topLevel = all.filter { it.parentTaskId == null && it.archivedAt == null }
    val openTasks = topLevel.filter { it.completedAt == null }.sortedWith(compareBy({ it.position }, { it.number }))
    val done = topLevel.filter { it.completedAt != null }.sortedByDescending { it.completedAt }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        if (canEdit) {
            item(key = "quick-add") { QuickAdd(stringResource(Res.string.task_quick_add), Modifier.padding(16.dp)) { model.quickAdd(it) } }
        }
        if (openTasks.isEmpty() && done.isEmpty()) item(key = "empty") { EmptyState(stringResource(Res.string.list_empty)) }
        items(openTasks, key = { it.id.toString() }) { task ->
            TaskRow(task, stages, task.id == selected, task.id in pending, canEdit, model, {
                open(task)
            }, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
        }
        if (done.isNotEmpty()) {
            item(key = "done-toggle") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            setShowCompleted(
                                !showCompleted,
                            )
                        }.padding(horizontal = 16.dp, vertical = 12.dp)
                        .animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rotation by animateFloatAsState(if (showCompleted) 0f else -90f, Motion.fast())
                    Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(Res.string.list_completed_count, done.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (showCompleted) {
                items(done, key = { it.id.toString() }) { task ->
                    TaskRow(task, stages, task.id == selected, task.id in pending, canEdit, model, {
                        open(task)
                    }, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
                }
            }
        }
    }
}

/** A field that adds an item on Enter and stays focused for the next one. */
@Composable
fun QuickAdd(
    placeholder: String,
    modifier: Modifier = Modifier,
    onAdd: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(PmsIcons.Add, null) },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
        modifier =
            modifier
                .fillMaxWidth()
                .onEscape { text = "" }
                .onEnter {
                    if (text.isNotBlank()) {
                        onAdd(text.trim())
                        text = ""
                    }
                },
    )
}

@Composable
private fun TaskRow(
    task: TaskDto,
    stages: List<StageDto>,
    selected: Boolean,
    pending: Boolean,
    canEdit: Boolean,
    model: TaskListModel,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val done = task.completedAt != null
    val fade by animateFloatAsState(if (done || pending) 0.55f else 1f, Motion.fast())
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        Motion.fast(),
    )
    val users by model.graph.users.users
        .collectAsState()
    Column(modifier.background(background)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = !pending,
                    onClick = onOpen,
                ).heightIn(min = 56.dp)
                .padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = done, onCheckedChange = { model.toggleDone(task) }, enabled = canEdit && !pending)
            Column(Modifier.weight(1f).alpha(fade).padding(vertical = 8.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                TaskMeta(task, users.let { map -> task.assigneeIds.mapNotNull { map[it]?.displayName } })
            }
            StageMenu(model.stage(task.stageId), stages, enabled = canEdit && !pending) { model.setStage(task, it) }
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

/** Due date, priority, subtasks and assignees in one compact line (only what is set). */
@Composable
fun TaskMeta(
    task: TaskDto,
    assignees: List<String>,
) {
    val hasAny = task.dueDate != null || task.subtaskCount > 0 || assignees.isNotEmpty() || task.priority != null
    if (!hasAny) return
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PriorityFlag(task.priority)
        task.dueDate?.let { DueDate(it, task.completedAt != null) }
        if (task.subtaskCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PmsIcons.Subtask, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    task.subtaskCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (assignees.isNotEmpty()) AvatarStack(assignees, 20.dp)
    }
}

/** The stage chip; tapping it offers the other stages. */
@Composable
fun StageMenu(
    stage: StageDto?,
    stages: List<StageDto>,
    enabled: Boolean,
    onSelect: (StageDto) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        StageChip(stage, onClick = if (enabled) ({ open = true }) else null)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            stages.filter { it.id != stage?.id }.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name) },
                    leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(option.color, option.category))) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun Board(
    tasks: List<TaskDto>,
    stages: List<StageDto>,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    model: TaskListModel,
    open: (TaskDto) -> Unit,
) {
    val byStage = tasks.groupBy { it.stageId }
    val users by model.graph.users.users
        .collectAsState()
    LazyRow(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(stages, key = { it.id.toString() }) { stage ->
            val column = byStage[stage.id].orEmpty().sortedWith(compareBy({ it.position }, { it.number }))
            Surface(
                Modifier.width(280.dp).fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(8.dp)) {
                    Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        StageChip(stage)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            column.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (canEdit && stage.category == StageCategory.NOT_STARTED && stage.id ==
                        model.workflow.value
                            ?.initialStage
                            ?.id
                    ) {
                        QuickAdd(
                            stringResource(Res.string.task_quick_add).substringBefore(" ("),
                            Modifier.padding(vertical = 4.dp),
                        ) { model.quickAdd(it) }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                        if (column.isEmpty()) item { EmptyState(stringResource(Res.string.list_no_tasks_in_stage)) }
                        items(column, key = { it.id.toString() }) { task ->
                            Card(
                                onClick = { open(task) },
                                enabled = task.id !in pending,
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            if (task.id ==
                                                selected
                                            ) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLowest
                                            },
                                    ),
                                modifier = Modifier.fillMaxWidth().animateItem(Motion.fast(), Motion.placement, Motion.fast()),
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.weight(1f)) { TaskMeta(task, task.assigneeIds.mapNotNull { users[it]?.displayName }) }
                                        StageMenu(stage, stages, enabled = canEdit && task.id !in pending) { model.setStage(task, it) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
