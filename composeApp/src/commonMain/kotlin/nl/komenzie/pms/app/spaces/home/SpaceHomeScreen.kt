package nl.komenzie.pms.app.spaces.home

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.LiveIndicator
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.layout.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.home_current_projects
import nl.komenzie.pms.app.resources.home_no_spaces
import nl.komenzie.pms.app.resources.space_new
import nl.komenzie.pms.app.resources.space_new_sub
import nl.komenzie.pms.app.resources.space_no_lists
import nl.komenzie.pms.app.resources.space_sections
import nl.komenzie.pms.app.resources.space_subspaces
import nl.komenzie.pms.app.resources.spaces_title
import nl.komenzie.pms.app.richtext.AsciiDocText
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.SpaceIndex
import nl.komenzie.pms.app.spaces.SpaceModel
import nl.komenzie.pms.app.spaces.isOpen
import nl.komenzie.pms.app.spaces.switcher.spaceName
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** A space's start page: its sub-spaces, running projects and sections. For the global space, all of Kom en Zie. */
@Composable
fun SpaceHomeScreen(id: Uuid) {
    val graph = LocalGraph.current
    val nav = graph.navigator
    val model = rememberModel(id) { SpaceModel(graph, id, it) }
    val spaces by model.spaces.state.collectAsState()
    val lists by model.lists.state.collectAsState()
    val all = spaces.valueOrNull.orEmpty()
    val space = all.firstOrNull { it.id == id }
    val global = id == WellKnownIds.GLOBAL_SPACE
    var newSpace by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PmsCenteredTopBar(spaceName(all, id)) {
                LiveIndicator()
                if (space?.myPermission == PermissionLevel.MANAGE) SpaceHomeMenu(global, onNewSpace = { newSpace = true })
            }
        },
    ) { padding ->
        LoadContent(lists, model.lists::refresh, Modifier.padding(padding)) { bySpace ->
            val index = SpaceIndex(all)
            val subSpaces = index.childrenOf(id)
            val open = bySpace.values.flatten()
            val projects =
                open
                    .filter { it.isOpen(TaskListKind.PROJECT) }
                    .sortedWith(compareBy(nullsLast()) { it.startDate })
            val sections = open.filter { it.isOpen(TaskListKind.SECTION) }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                space?.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item(key = "description") {
                        AsciiDocText(description, onOpenAttachment = {
                            graph.platform.openInNewTab(graph.api.contentUrl(it))
                        }, modifier = Modifier.padding(top = 8.dp).widthIn(max = ReadableWidth))
                    }
                }
                if (subSpaces.isNotEmpty()) {
                    item(
                        key = "h-sub",
                    ) { SectionHeader(stringResource(if (global) Res.string.spaces_title else Res.string.space_subspaces)) }
                    item(key = "sub") { SubSpaceTiles(subSpaces, index, bySpace) { nav.selectSpace(it, Tab.HOME) } }
                }
                if (global && subSpaces.isEmpty()) item(key = "no-spaces") { EmptyState(stringResource(Res.string.home_no_spaces)) }
                if (!global && projects.isEmpty() &&
                    sections.isEmpty()
                ) {
                    item(key = "empty") { EmptyState(stringResource(Res.string.space_no_lists)) }
                }
                val location = { list: TaskListDto -> index.path(list.spaceId).takeIf { list.spaceId != id } }
                val open = { list: TaskListDto -> nav.push(Route.TaskList(list.id)) }
                listPreview(
                    "projects",
                    Res.string.home_current_projects,
                    projects,
                    max = 5,
                    location,
                    onShowAll = { nav.select(Tab.PROJECTS) },
                    open,
                )
                listPreview(
                    "sections",
                    Res.string.space_sections,
                    sections,
                    max = 6,
                    location,
                    onShowAll = { nav.select(Tab.SECTIONS) },
                    open,
                )
            }
        }
    }
    if (newSpace) {
        NameDialog(
            stringResource(if (global) Res.string.space_new else Res.string.space_new_sub),
            onDismiss = { newSpace = false },
            onConfirm = model::createSpace,
        )
    }
}
