package nl.komenzie.pms.app.mytasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.Checkbox
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.HorizontalDivider
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.Scaffold
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.today
import nl.komenzie.pms.app.lists.StageMenu
import nl.komenzie.pms.app.lists.TaskMeta
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.group_completed
import nl.komenzie.pms.app.resources.group_later
import nl.komenzie.pms.app.resources.group_no_date
import nl.komenzie.pms.app.resources.group_overdue
import nl.komenzie.pms.app.resources.group_today
import nl.komenzie.pms.app.resources.group_week
import nl.komenzie.pms.app.resources.my_tasks_empty
import nl.komenzie.pms.app.resources.nav_my_work
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.LiveIndicator
import nl.komenzie.pms.app.spaces.SpaceIndex
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.MyTaskDto
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.uuid.Uuid

private class MyTasksModel(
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

/** The user's tasks in a space and its sub-spaces; in the global space, all of them. */
@Composable
fun MyTasksScreen(space: Uuid) {
    val graph = LocalGraph.current
    val model = rememberModel { MyTasksModel(graph, it) }
    val load by model.tasks.state.collectAsState()
    val spaces by model.spaces.state.collectAsState()
    val inSpace =
        remember(space, spaces) {
            if (space ==
                WellKnownIds.GLOBAL_SPACE
            ) {
                null
            } else {
                SpaceIndex(spaces.valueOrNull.orEmpty()).subtree(space).mapTo(HashSet()) { it.id }
            }
        }
    Scaffold(topBar = { PmsCenteredTopBar(stringResource(Res.string.nav_my_work), actions = { LiveIndicator() }) }) { padding ->
        LoadContent(load, model.tasks::refresh, Modifier.padding(padding)) { everything ->
            val all = if (inSpace == null) everything else everything.filter { it.spaceId in inSpace }
            val today = today()
            val week = today.plus(DatePeriod(days = 7))
            val (done, open) = all.partition { it.task.completedAt != null }
            val groups: List<Pair<StringResource, List<MyTaskDto>>> =
                listOf(
                    Res.string.group_overdue to open.filter { it.task.dueDate?.let { d -> d < today } == true },
                    Res.string.group_today to open.filter { it.task.dueDate == today },
                    Res.string.group_week to open.filter { it.task.dueDate?.let { d -> d > today && d <= week } == true },
                    Res.string.group_later to open.filter { it.task.dueDate?.let { d -> d > week } == true },
                    Res.string.group_no_date to open.filter { it.task.dueDate == null },
                    Res.string.group_completed to done,
                ).filter { it.second.isNotEmpty() }
            if (open.isEmpty() && done.isEmpty()) {
                EmptyState(stringResource(Res.string.my_tasks_empty))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                    groups.forEach { (title, items) ->
                        item(key = "h-$title") { SectionHeader(stringResource(title), Modifier.padding(horizontal = 16.dp).animateItem()) }
                        items(items, key = { it.task.id.toString() }) { item ->
                            MyTaskRow(item, model, Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyTaskRow(
    item: MyTaskDto,
    model: MyTasksModel,
    modifier: Modifier = Modifier,
) {
    val done = item.task.completedAt != null
    val fade by animateFloatAsState(if (done) 0.55f else 1f, Motion.fast())
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    model.graph.navigator.push(Route.Task(item.task.id))
                }.heightIn(min = 64.dp)
                .padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(done, onCheckedChange = { model.toggleDone(item) })
            Column(Modifier.weight(1f).alpha(fade).padding(vertical = 8.dp)) {
                Text(
                    item.task.title,
                    style = PmsTheme.type.body,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.spaceName} › ${item.listName}",
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                    maxLines = 1,
                )
                TaskMeta(item.task.copy(assigneeIds = emptyList()), emptyList())
            }
            StageMenu(item.stage, item.stages, enabled = true) { model.setStage(item, it) }
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), color = PmsTheme.colors.borderSubtle)
    }
}
