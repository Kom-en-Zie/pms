package nl.komenzie.pms.app.mytasks

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus
import nl.komenzie.pms.app.components.LiveIndicator
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.layout.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.format.today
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
import nl.komenzie.pms.app.spaces.SpaceIndex
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.task.MyTaskDto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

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
