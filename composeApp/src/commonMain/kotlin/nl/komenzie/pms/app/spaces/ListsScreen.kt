package nl.komenzie.pms.app.spaces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.LiveIndicator
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.AccentFab
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.lists_global_hint
import nl.komenzie.pms.app.resources.nav_projects
import nl.komenzie.pms.app.resources.nav_sections
import nl.komenzie.pms.app.resources.project_new
import nl.komenzie.pms.app.resources.projects_empty
import nl.komenzie.pms.app.resources.section_new
import nl.komenzie.pms.app.resources.sections_empty
import nl.komenzie.pms.app.resources.space_closed_projects
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.TaskListKind
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** The sections or the projects of a space and its sub-spaces, grouped per space. */
@Composable
fun ListsScreen(
    id: Uuid,
    kind: TaskListKind,
) {
    val graph = LocalGraph.current
    val nav = graph.navigator
    val model = rememberModel(id, kind) { SpaceModel(graph, id, it) }
    val spaces by model.spaces.state.collectAsState()
    val lists by model.lists.state.collectAsState()
    val all = spaces.valueOrNull.orEmpty()
    val space = all.firstOrNull { it.id == id }
    val global = id == WellKnownIds.GLOBAL_SPACE
    val projects = kind == TaskListKind.PROJECT
    var creating by remember { mutableStateOf(false) }
    var showClosed by rememberSaveable(id) { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PmsCenteredTopBar(
                stringResource(if (projects) Res.string.nav_projects else Res.string.nav_sections),
                actions = { LiveIndicator() },
            )
        },
        floatingActionButton =
            if (!global && space?.myPermission?.includes(PermissionLevel.EDIT) == true) {
                {
                    AccentFab(
                        stringResource(if (projects) Res.string.project_new else Res.string.section_new),
                        PmsIcons.Add,
                        onClick = { creating = true },
                    )
                }
            } else {
                null
            },
    ) { padding ->
        LoadContent(lists, model.lists::refresh, Modifier.padding(padding)) { bySpace ->
            val index = SpaceIndex(all)
            val groups =
                bySpace.mapNotNull { (spaceId, inSpace) ->
                    inSpace
                        .filter { it.isOpen(kind) }
                        .let { open -> if (projects) open.sortedWith(compareBy(nullsLast()) { it.startDate }) else open }
                        .takeIf { it.isNotEmpty() }
                        ?.let { spaceId to it }
                }
            val closed =
                if (projects) {
                    bySpace.values.flatten().filter { it.kind == kind && it.archivedAt == null && !it.isTemplate && it.status.isClosed }
                } else {
                    emptyList()
                }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
                if (groups.isEmpty() && closed.isEmpty()) {
                    item(key = "empty") {
                        val empty = stringResource(if (projects) Res.string.projects_empty else Res.string.sections_empty)
                        EmptyState(if (global) empty + " " + stringResource(Res.string.lists_global_hint) else empty)
                    }
                }
                groups.forEach { (spaceId, inSpace) ->
                    // Name the space when the lists come from more than this space alone.
                    if (spaceId != id || groups.size > 1) item(key = "h-$spaceId") { SectionHeader(index.path(spaceId)) }
                    items(inSpace, key = { it.id.toString() }) { list ->
                        ListRow(list, null, Modifier.animateItem()) { nav.push(Route.TaskList(list.id)) }
                    }
                }
                if (closed.isNotEmpty()) {
                    item(key = "h-closed") {
                        SectionHeader(stringResource(Res.string.space_closed_projects), Modifier.clickable { showClosed = !showClosed }) {
                            val rotation by animateFloatAsState(if (showClosed) 0f else -90f, Motion.fast())
                            Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation))
                        }
                    }
                    if (showClosed) {
                        items(closed, key = { it.id.toString() }) { list ->
                            ListRow(list, index.path(list.spaceId).takeIf { list.spaceId != id }, Modifier.animateItem()) {
                                nav.push(Route.TaskList(list.id))
                            }
                        }
                    }
                }
            }
        }
    }
    if (creating) {
        NewListDialog(
            kind = kind,
            templates =
                lists.valueOrNull
                    ?.get(id)
                    .orEmpty()
                    .filter { it.isTemplate && it.archivedAt == null && it.kind == kind },
            onDismiss = { creating = false },
            onCreate = model::createList,
        )
    }
}
