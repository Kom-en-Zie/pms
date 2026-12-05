package nl.komenzie.pms.app.spaces

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LiveConnection
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.AccentFab
import nl.komenzie.pms.app.designsystem.AlertDialog
import nl.komenzie.pms.app.designsystem.Button
import nl.komenzie.pms.app.designsystem.Card
import nl.komenzie.pms.app.designsystem.DateChip
import nl.komenzie.pms.app.designsystem.DropdownMenu
import nl.komenzie.pms.app.designsystem.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.FilterChip
import nl.komenzie.pms.app.designsystem.HorizontalDivider
import nl.komenzie.pms.app.designsystem.Icon
import nl.komenzie.pms.app.designsystem.IconButton
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.OutlinedTextField
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.PmsTopBar
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.Scaffold
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.Surface
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.TextButton
import nl.komenzie.pms.app.designsystem.formatDate
import nl.komenzie.pms.app.designsystem.isWide
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.parseHexColor
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.action_more
import nl.komenzie.pms.app.resources.home_current_projects
import nl.komenzie.pms.app.resources.home_no_spaces
import nl.komenzie.pms.app.resources.home_show_all
import nl.komenzie.pms.app.resources.list_end
import nl.komenzie.pms.app.resources.list_from_template
import nl.komenzie.pms.app.resources.list_kind_project_hint
import nl.komenzie.pms.app.resources.list_kind_section_hint
import nl.komenzie.pms.app.resources.list_start
import nl.komenzie.pms.app.resources.list_status_CANCELLED
import nl.komenzie.pms.app.resources.list_status_COMPLETED
import nl.komenzie.pms.app.resources.list_status_ON_HOLD
import nl.komenzie.pms.app.resources.lists_global_hint
import nl.komenzie.pms.app.resources.live_connected
import nl.komenzie.pms.app.resources.live_connecting
import nl.komenzie.pms.app.resources.live_disconnected
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.nav_projects
import nl.komenzie.pms.app.resources.nav_sections
import nl.komenzie.pms.app.resources.none
import nl.komenzie.pms.app.resources.project_new
import nl.komenzie.pms.app.resources.projects_empty
import nl.komenzie.pms.app.resources.section_new
import nl.komenzie.pms.app.resources.sections_empty
import nl.komenzie.pms.app.resources.space_closed_projects
import nl.komenzie.pms.app.resources.space_new
import nl.komenzie.pms.app.resources.space_new_sub
import nl.komenzie.pms.app.resources.space_no_lists
import nl.komenzie.pms.app.resources.space_projects
import nl.komenzie.pms.app.resources.space_sections
import nl.komenzie.pms.app.resources.space_subspaces
import nl.komenzie.pms.app.resources.space_tile_counts
import nl.komenzie.pms.app.resources.spaces_title
import nl.komenzie.pms.app.richtext.AsciiDocText
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.CreateTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** All spaces the user can see; shared by the spaces screens through the cache. */
fun spacesResource(
    graph: AppGraph,
    scope: CoroutineScope,
): Resource<List<SpaceDto>> =
    Resource(graph, scope, "spaces") { graph.api.get<List<SpaceDto>>(ApiPaths.SPACES) }.also { resource ->
        scope.launch { graph.changes(EntityType.SPACE, EntityType.SPACE_GRANT).collect { resource.refresh() } }
    }

/** The visible spaces as a tree under the global space (a space whose parent is hidden hangs under it). */
class SpaceIndex(
    spaces: List<SpaceDto>,
) {
    private val byId = spaces.associateBy { it.id }
    private val visible = spaces.filter { it.kind == SpaceKind.SPACE && it.archivedAt == null }
    private val children =
        visible
            .groupBy { space -> space.parentId?.takeIf { parent -> visible.any { it.id == parent } } ?: WellKnownIds.GLOBAL_SPACE }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.position }, { it.name.lowercase() })) }

    fun childrenOf(id: Uuid): List<SpaceDto> = children[id].orEmpty()

    /** [root] and everything under it, in tree order; every space for the global space. */
    fun subtree(root: Uuid): List<SpaceDto> {
        fun walk(id: Uuid): List<SpaceDto> = childrenOf(id).flatMap { listOf(it) + walk(it.id) }
        return listOfNotNull(visible.firstOrNull { it.id == root }) + walk(root)
    }

    /** "Media › Streaming": where a space sits under Kom en Zie. */
    fun path(id: Uuid): String =
        generateSequence(byId[id]) { space -> space.parentId?.let { byId[it] } }
            .filter { it.kind == SpaceKind.SPACE }
            .toList()
            .reversed()
            .joinToString(" › ") { it.name }
}

/** Live-update connection state; text, not colour alone. */
@Composable
fun LiveIndicator() {
    val connection by LocalGraph.current.live.connection
        .collectAsState()
    val (text, color) =
        when (connection) {
            LiveConnection.CONNECTED -> stringResource(Res.string.live_connected) to PmsTheme.colors.contentEmphasis
            LiveConnection.CONNECTING -> stringResource(Res.string.live_connecting) to PmsTheme.colors.contentSubtle
            LiveConnection.DISCONNECTED -> stringResource(Res.string.live_disconnected) to PmsTheme.colors.error
        }
    Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.size(8.dp), shape = PmsTheme.shapes.large, color = color) {}
        Spacer(Modifier.width(6.dp))
        Text(text, style = PmsTheme.type.bodySmall, color = color)
    }
}

// --- The pages of a space -------------------------------------------------------------------

/** A space with the lists of it and its sub-spaces (of all spaces for the global space), per space in tree order. */
private class SpaceModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    val spaces = spacesResource(graph, scope)
    val lists =
        Resource(graph, scope, "tree-lists:$id") {
            val tree = SpaceIndex(graph.api.get<List<SpaceDto>>(ApiPaths.SPACES)).subtree(id)
            coroutineScope {
                tree
                    .map { space ->
                        async {
                            space.id to
                                graph.api.get<List<TaskListDto>>(ApiPaths.spaceLists(space.id) + "?includeTemplates=true")
                        }
                    }.awaitAll()
                    .toMap()
            }
        }

    init {
        scope.launch { graph.changes(EntityType.TASK_LIST, EntityType.SPACE).collect { lists.refresh() } }
    }

    fun createSpace(name: String) =
        graph.launchAttempt {
            val created = graph.api.post<CreateSpaceRequest, SpaceDto>(ApiPaths.SPACES, CreateSpaceRequest(id, name))
            spaces.refresh()
            graph.navigator.selectSpace(created.id, Tab.HOME)
        }

    fun createList(request: CreateTaskListRequest) =
        graph.launchAttempt {
            val created = graph.api.post<CreateTaskListRequest, TaskListDto>(ApiPaths.spaceLists(id), request)
            lists.refresh()
            graph.navigator.push(Route.TaskList(created.id))
        }
}

private fun TaskListDto.isOpen(kind: TaskListKind) = this.kind == kind && archivedAt == null && !isTemplate && !status.isClosed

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
    var menu by remember { mutableStateOf(false) }
    var newSpace by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PmsCenteredTopBar(spaceName(all, id)) {
                LiveIndicator()
                if (space?.myPermission == PermissionLevel.MANAGE) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, stringResource(Res.string.action_more)) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(if (global) Res.string.space_new else Res.string.space_new_sub)) },
                                onClick = {
                                    menu = false
                                    newSpace = true
                                },
                                leadingIcon = { Icon(PmsIcons.Folder, null) },
                            )
                        }
                    }
                }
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
            val wide = isWide()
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
                    item(key = "sub") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            subSpaces.forEach { sub ->
                                val inside = index.subtree(sub.id).flatMap { bySpace[it.id].orEmpty() }
                                SpaceTile(
                                    sub,
                                    sections = inside.count { it.isOpen(TaskListKind.SECTION) },
                                    projects = inside.count { it.isOpen(TaskListKind.PROJECT) },
                                    modifier = if (wide) Modifier.width(280.dp) else Modifier.fillMaxWidth(),
                                ) { nav.selectSpace(sub.id, Tab.HOME) }
                            }
                        }
                    }
                }
                if (global && subSpaces.isEmpty()) item(key = "no-spaces") { EmptyState(stringResource(Res.string.home_no_spaces)) }
                if (!global && projects.isEmpty() &&
                    sections.isEmpty()
                ) {
                    item(key = "empty") { EmptyState(stringResource(Res.string.space_no_lists)) }
                }
                if (projects.isNotEmpty()) {
                    item(key = "h-projects") {
                        SectionHeader(stringResource(Res.string.home_current_projects)) {
                            TextButton(onClick = { nav.select(Tab.PROJECTS) }) { Text(stringResource(Res.string.home_show_all)) }
                        }
                    }
                    items(projects.take(5), key = { "p-${it.id}" }) { list ->
                        ListRow(list, index.path(list.spaceId).takeIf { list.spaceId != id }, Modifier.animateItem()) {
                            nav.push(Route.TaskList(list.id))
                        }
                    }
                }
                if (sections.isNotEmpty()) {
                    item(key = "h-sections") {
                        SectionHeader(stringResource(Res.string.space_sections)) {
                            TextButton(onClick = { nav.select(Tab.SECTIONS) }) { Text(stringResource(Res.string.home_show_all)) }
                        }
                    }
                    items(sections.take(6), key = { "s-${it.id}" }) { list ->
                        ListRow(list, index.path(list.spaceId).takeIf { list.spaceId != id }, Modifier.animateItem()) {
                            nav.push(Route.TaskList(list.id))
                        }
                    }
                }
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

/** A sub-space as a Tractie tile: its name and how much is in it. */
@Composable
private fun SpaceTile(
    space: SpaceDto,
    sections: Int,
    projects: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(modifier, onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PmsIcons.Folder, null, tint = parseHexColor(space.color) ?: PmsTheme.colors.contentEmphasis)
                Spacer(Modifier.width(12.dp))
                Text(
                    space.name,
                    style = PmsTheme.type.subheading,
                    color = PmsTheme.colors.contentEmphasis,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(PmsIcons.ChevronRight, null, tint = PmsTheme.colors.contentSubtle)
            }
            Text(
                stringResource(Res.string.space_tile_counts, sections, projects),
                style = PmsTheme.type.bodySmall,
                color = PmsTheme.colors.contentSubtle,
            )
        }
    }
}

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

@Composable
private fun NavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = PmsTheme.colors.contentEmphasis)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PmsTheme.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.invoke()
            }
            Icon(PmsIcons.ChevronRight, null, tint = PmsTheme.colors.contentSubtle)
        }
        HorizontalDivider()
    }
}

@Composable
private fun ListRow(
    list: TaskListDto,
    /** Where the list lives, when that is not the space being shown. */
    location: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val period = listOfNotNull(list.startDate, list.endDate).map { formatDate(it) }.joinToString(" – ").takeIf { it.isNotEmpty() }
    val status =
        when (list.status) {
            TaskListStatus.ON_HOLD -> stringResource(Res.string.list_status_ON_HOLD)
            TaskListStatus.COMPLETED -> stringResource(Res.string.list_status_COMPLETED)
            TaskListStatus.CANCELLED -> stringResource(Res.string.list_status_CANCELLED)
            TaskListStatus.ACTIVE -> null
        }
    val subtitleText = listOfNotNull(location, period, status).joinToString(" · ")
    NavRow(
        if (list.kind == TaskListKind.PROJECT) PmsIcons.Event else PmsIcons.Section,
        list.name,
        subtitleText
            .takeIf {
                it.isNotEmpty()
            }?.let { { Text(it, style = PmsTheme.type.bodySmall, color = PmsTheme.colors.contentSubtle) } },
        modifier,
        onClick,
    )
}

/** A dialog asking for one name. */
@Composable
fun NameDialog(
    title: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun submit() {
        if (name.isNotBlank()) {
            onDismiss()
            onConfirm(name.trim())
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(Res.string.name)) },
                singleLine = true,
                keyboardActions =
                    androidx.compose.foundation.text
                        .KeyboardActions(onDone = { submit() }),
                modifier = Modifier.focusRequester(focus).onEnter(::submit),
            )
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = name.isNotBlank(),
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun NewListDialog(
    kind: TaskListKind,
    templates: List<TaskListDto>,
    onDismiss: () -> Unit,
    onCreate: (CreateTaskListRequest) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var start by remember { mutableStateOf<LocalDate?>(null) }
    var end by remember { mutableStateOf<LocalDate?>(null) }
    var template by remember { mutableStateOf<TaskListDto?>(null) }
    var templateMenu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun submit() {
        if (name.isBlank()) return
        onDismiss()
        onCreate(
            CreateTaskListRequest(
                kind = kind,
                name = name.trim(),
                startDate = start.takeIf { kind == TaskListKind.PROJECT },
                endDate = end.takeIf { kind == TaskListKind.PROJECT },
                templateId = template?.id,
            ),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (kind == TaskListKind.PROJECT) Res.string.project_new else Res.string.section_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(
                        if (kind ==
                            TaskListKind.SECTION
                        ) {
                            Res.string.list_kind_section_hint
                        } else {
                            Res.string.list_kind_project_hint
                        },
                    ),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(Res.string.name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).onEnter(::submit),
                )
                androidx.compose.animation.AnimatedVisibility(
                    kind == TaskListKind.PROJECT,
                    enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
                    exit = shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateChip(start, stringResource(Res.string.list_start), { start = it })
                            DateChip(end, stringResource(Res.string.list_end), { end = it })
                        }
                        if (templates.isNotEmpty()) {
                            Box {
                                TextButton(onClick = { templateMenu = true }) {
                                    Text(
                                        stringResource(Res.string.list_from_template) + ": " +
                                            (template?.name ?: stringResource(Res.string.none)),
                                    )
                                }
                                DropdownMenu(templateMenu, onDismissRequest = { templateMenu = false }) {
                                    DropdownMenuItem(text = { Text(stringResource(Res.string.none)) }, onClick = {
                                        template = null
                                        templateMenu = false
                                    })
                                    templates.forEach { option ->
                                        DropdownMenuItem(text = { Text(option.name) }, onClick = {
                                            template = option
                                            templateMenu = false
                                        })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                enabled = name.isNotBlank(),
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
