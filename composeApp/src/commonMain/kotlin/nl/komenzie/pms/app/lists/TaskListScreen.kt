package nl.komenzie.pms.app.lists

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.PmsTopBar
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.overlay.ConfirmDialog
import nl.komenzie.pms.app.lists.board.Board
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_rename
import nl.komenzie.pms.app.resources.list_delete
import nl.komenzie.pms.app.resources.list_delete_confirm
import nl.komenzie.pms.app.resources.list_view_board
import nl.komenzie.pms.app.resources.list_view_list
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.list.UpdateTaskListRequest
import nl.komenzie.pms.shared.task.TaskDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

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
                // Leaves the list, also when a task is open beside it (the task has its own back arrow).
                onBack = { graph.navigator.leave(Route.TaskList(id)) },
            ) {
                IconButton(onClick = { board = !board }) {
                    Icon(
                        if (board) PmsIcons.ListView else PmsIcons.Board,
                        stringResource(if (board) Res.string.list_view_list else Res.string.list_view_board),
                    )
                }
                if (current != null) {
                    TaskListMenu(
                        list = current,
                        showCompleted = showCompleted,
                        canEdit = canEdit,
                        canManage = level == PermissionLevel.MANAGE,
                        onToggleCompleted = { showCompleted = !showCompleted },
                        onSetStatus = { model.update(UpdateTaskListRequest(status = it)) },
                        onRename = { renaming = true },
                        onArchive = {
                            model.update(UpdateTaskListRequest(archived = true))
                            graph.navigator.leave(Route.TaskList(id))
                        },
                        onDelete = { deleting = true },
                    )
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
