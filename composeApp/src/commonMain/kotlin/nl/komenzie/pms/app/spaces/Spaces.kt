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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LiveConnection
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.DateChip
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTopBar
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.formatDate
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.parseHexColor
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.home_no_spaces
import nl.komenzie.pms.app.resources.list_end
import nl.komenzie.pms.app.resources.list_from_template
import nl.komenzie.pms.app.resources.list_kind_project
import nl.komenzie.pms.app.resources.list_kind_project_hint
import nl.komenzie.pms.app.resources.list_kind_section
import nl.komenzie.pms.app.resources.list_kind_section_hint
import nl.komenzie.pms.app.resources.list_new
import nl.komenzie.pms.app.resources.list_start
import nl.komenzie.pms.app.resources.list_status_CANCELLED
import nl.komenzie.pms.app.resources.list_status_COMPLETED
import nl.komenzie.pms.app.resources.list_status_ON_HOLD
import nl.komenzie.pms.app.resources.live_connected
import nl.komenzie.pms.app.resources.live_connecting
import nl.komenzie.pms.app.resources.live_disconnected
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.none
import nl.komenzie.pms.app.resources.space_closed_projects
import nl.komenzie.pms.app.resources.space_manage
import nl.komenzie.pms.app.resources.space_new
import nl.komenzie.pms.app.resources.space_new_sub
import nl.komenzie.pms.app.resources.space_no_lists
import nl.komenzie.pms.app.resources.space_projects
import nl.komenzie.pms.app.resources.space_sections
import nl.komenzie.pms.app.resources.space_subspaces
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

// --- The tree of spaces ----------------------------------------------------------------------

private class SpacesModel(
    val graph: AppGraph,
    scope: CoroutineScope,
) {
    val spaces = spacesResource(graph, scope)
    val expanded = mutableStateOf(setOf<Uuid>())

    fun create(name: String) =
        graph.launchAttempt {
            val created = graph.api.post<CreateSpaceRequest, SpaceDto>(ApiPaths.SPACES, CreateSpaceRequest(WellKnownIds.GLOBAL_SPACE, name))
            spaces.refresh()
            graph.navigator.push(Route.Space(created.id))
        }
}

@Composable
fun SpacesScreen() {
    val graph = LocalGraph.current
    val model = rememberModel { SpacesModel(graph, it) }
    val load by model.spaces.state.collectAsState()
    var creating by remember { mutableStateOf(false) }
    val canCreateTopLevel = load.valueOrNull?.firstOrNull { it.kind == SpaceKind.GLOBAL }?.myPermission == PermissionLevel.MANAGE

    Scaffold(
        topBar = { PmsCenteredTopBar(stringResource(Res.string.spaces_title), actions = { LiveIndicator() }) },
        floatingActionButton = {
            if (canCreateTopLevel) {
                ExtendedFloatingActionButton(
                    onClick = { creating = true },
                    icon = { Icon(PmsIcons.Add, null) },
                    text = { Text(stringResource(Res.string.space_new)) },
                )
            }
        },
    ) { padding ->
        LoadContent(load, model.spaces::refresh, Modifier.padding(padding)) { spaces ->
            val visible = spaces.filter { it.kind == SpaceKind.SPACE && it.archivedAt == null }
            val ids = visible.mapTo(HashSet()) { it.id }
            val children = visible.groupBy { it.parentId?.takeIf { p -> p in ids } }
            val expandedIds by model.expanded
            if (visible.isEmpty()) {
                EmptyState(stringResource(Res.string.home_no_spaces))
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 88.dp)) {
                    fun rows(
                        parent: Uuid?,
                        depth: Int,
                    ): List<Pair<SpaceDto, Int>> =
                        children[parent].orEmpty().sortedWith(compareBy({ it.position }, { it.name.lowercase() })).flatMap { space ->
                            listOf(space to depth) + if (space.id in expandedIds) rows(space.id, depth + 1) else emptyList()
                        }
                    items(rows(null, 0), key = { it.first.id.toString() }) { (space, depth) ->
                        SpaceRow(
                            space = space,
                            depth = depth,
                            hasChildren = children[space.id].orEmpty().isNotEmpty(),
                            expanded = space.id in expandedIds,
                            onToggle = {
                                model.expanded.value =
                                    if (space.id in expandedIds) expandedIds - space.id else expandedIds + space.id
                            },
                            onOpen = { graph.navigator.push(Route.Space(space.id)) },
                            modifier =
                                Modifier.animateItem(
                                    fadeInSpec = Motion.fast(),
                                    placementSpec = Motion.placement,
                                    fadeOutSpec = Motion.fast(),
                                ),
                        )
                    }
                }
            }
        }
    }
    if (creating) NameDialog(stringResource(Res.string.space_new), onDismiss = { creating = false }, onConfirm = model::create)
}

@Composable
private fun SpaceRow(
    space: SpaceDto,
    depth: Int,
    hasChildren: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, Motion.fast())
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .heightIn(min = 56.dp)
            .padding(start = 8.dp + 20.dp * depth, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (hasChildren) {
                IconButton(onClick = onToggle) { Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation)) }
            }
        }
        Icon(PmsIcons.Folder, null, tint = parseHexColor(space.color) ?: MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(
            space.name,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(PmsIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Live-update connection state; text, not colour alone. */
@Composable
fun LiveIndicator() {
    val connection by LocalGraph.current.live.connection
        .collectAsState()
    val (text, color) =
        when (connection) {
            LiveConnection.CONNECTED -> stringResource(Res.string.live_connected) to MaterialTheme.colorScheme.primary
            LiveConnection.CONNECTING -> stringResource(Res.string.live_connecting) to MaterialTheme.colorScheme.onSurfaceVariant
            LiveConnection.DISCONNECTED -> stringResource(Res.string.live_disconnected) to MaterialTheme.colorScheme.error
        }
    Row(Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.size(8.dp), shape = MaterialTheme.shapes.extraLarge, color = color) {}
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

// --- One space -------------------------------------------------------------------------------

private class SpaceModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    val spaces = spacesResource(graph, scope)
    val lists = Resource(graph, scope, "lists:$id") { graph.api.get<List<TaskListDto>>(ApiPaths.spaceLists(id) + "?includeTemplates=true") }

    init {
        scope.launch { graph.changes(EntityType.TASK_LIST) { it.spaceId == id }.collect { lists.refresh() } }
    }

    fun createSubSpace(name: String) =
        graph.launchAttempt {
            val created = graph.api.post<CreateSpaceRequest, SpaceDto>(ApiPaths.SPACES, CreateSpaceRequest(id, name))
            spaces.refresh()
            graph.navigator.push(Route.Space(created.id))
        }

    fun createList(request: CreateTaskListRequest) =
        graph.launchAttempt {
            val created = graph.api.post<CreateTaskListRequest, TaskListDto>(ApiPaths.spaceLists(id), request)
            lists.update { it + created }
            graph.navigator.push(Route.TaskList(created.id))
        }
}

@Composable
fun SpaceScreen(id: Uuid) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { SpaceModel(graph, id, it) }
    val spaces by model.spaces.state.collectAsState()
    val lists by model.lists.state.collectAsState()
    val space = spaces.valueOrNull?.firstOrNull { it.id == id }
    val level = space?.myPermission
    var menu by remember { mutableStateOf(false) }
    var newSubSpace by remember { mutableStateOf(false) }
    var newList by remember { mutableStateOf(false) }
    var showClosed by rememberSaveable(id) { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PmsTopBar(space?.name ?: "", onBack = graph.navigator::back) {
                if (level == PermissionLevel.MANAGE) {
                    IconButton(
                        onClick = { graph.navigator.push(Route.ManageSpace(id)) },
                    ) { Icon(PmsIcons.Settings, stringResource(Res.string.space_manage)) }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(Res.string.space_new_sub)) }, onClick = {
                                menu = false
                                newSubSpace = true
                            }, leadingIcon = { Icon(PmsIcons.Folder, null) })
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (level?.includes(PermissionLevel.EDIT) == true) {
                ExtendedFloatingActionButton(onClick = {
                    newList = true
                }, icon = { Icon(PmsIcons.Add, null) }, text = { Text(stringResource(Res.string.list_new)) })
            }
        },
    ) { padding ->
        LoadContent(lists, model.lists::refresh, Modifier.padding(padding)) { all ->
            val subSpaces =
                spaces.valueOrNull
                    .orEmpty()
                    .filter { it.parentId == id && it.archivedAt == null }
                    .sortedBy { it.position }
            val active = all.filter { it.archivedAt == null && !it.isTemplate }
            val sections = active.filter { it.kind == TaskListKind.SECTION }
            val projects = active.filter { it.kind == TaskListKind.PROJECT && !it.status.isClosed }
            val closed = active.filter { it.kind == TaskListKind.PROJECT && it.status.isClosed }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp)) {
                space?.description?.takeIf { it.isNotBlank() }?.let { description ->
                    item(key = "description") {
                        AsciiDocText(description, onOpenAttachment = {
                            graph.platform.openInNewTab(graph.api.contentUrl(it))
                        }, modifier = Modifier.padding(top = 8.dp).widthIn(max = ReadableWidth))
                    }
                }
                if (subSpaces.isNotEmpty()) {
                    item(key = "h-sub") { SectionHeader(stringResource(Res.string.space_subspaces)) }
                    items(subSpaces, key = { "s-${it.id}" }) { sub ->
                        NavRow(PmsIcons.Folder, sub.name, null, Modifier.animateItem()) { graph.navigator.push(Route.Space(sub.id)) }
                    }
                }
                if (active.isEmpty()) item(key = "empty") { EmptyState(stringResource(Res.string.space_no_lists)) }
                if (sections.isNotEmpty()) {
                    item(key = "h-sections") { SectionHeader(stringResource(Res.string.space_sections)) }
                    items(sections, key = {
                        it.id.toString()
                    }) { list -> ListRow(list, Modifier.animateItem()) { graph.navigator.push(Route.TaskList(list.id)) } }
                }
                if (projects.isNotEmpty()) {
                    item(key = "h-projects") { SectionHeader(stringResource(Res.string.space_projects)) }
                    items(projects, key = {
                        it.id.toString()
                    }) { list -> ListRow(list, Modifier.animateItem()) { graph.navigator.push(Route.TaskList(list.id)) } }
                }
                if (closed.isNotEmpty()) {
                    item(key = "h-closed") {
                        SectionHeader(stringResource(Res.string.space_closed_projects), Modifier.clickable { showClosed = !showClosed }) {
                            val rotation by animateFloatAsState(if (showClosed) 0f else -90f, Motion.fast())
                            Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation))
                        }
                    }
                    if (showClosed) {
                        items(closed, key = {
                            it.id.toString()
                        }) { list -> ListRow(list, Modifier.animateItem()) { graph.navigator.push(Route.TaskList(list.id)) } }
                    }
                }
            }
        }
    }
    if (newSubSpace) {
        NameDialog(stringResource(Res.string.space_new_sub), onDismiss = {
            newSubSpace = false
        }, onConfirm = model::createSubSpace)
    }
    if (newList) {
        NewListDialog(
            templates = lists.valueOrNull.orEmpty().filter { it.isTemplate && it.archivedAt == null },
            onDismiss = { newList = false },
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
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.invoke()
            }
            Icon(PmsIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider()
    }
}

@Composable
private fun ListRow(
    list: TaskListDto,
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
    val subtitleText = listOfNotNull(period, status).joinToString(" · ")
    NavRow(
        if (list.kind == TaskListKind.PROJECT) PmsIcons.Event else PmsIcons.Section,
        list.name,
        subtitleText
            .takeIf {
                it.isNotEmpty()
            }?.let { { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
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
        confirmButton = { Button(onClick = ::submit, enabled = name.isNotBlank()) { Text(stringResource(Res.string.action_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

@Composable
private fun NewListDialog(
    templates: List<TaskListDto>,
    onDismiss: () -> Unit,
    onCreate: (CreateTaskListRequest) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(TaskListKind.SECTION) }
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
        title = { Text(stringResource(Res.string.list_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    TaskListKind.entries.forEachIndexed { i, option ->
                        SegmentedButton(
                            selected = kind == option,
                            onClick = { kind = option },
                            shape = SegmentedButtonDefaults.itemShape(i, TaskListKind.entries.size),
                        ) {
                            Text(
                                stringResource(
                                    if (option ==
                                        TaskListKind.SECTION
                                    ) {
                                        Res.string.list_kind_section
                                    } else {
                                        Res.string.list_kind_project
                                    },
                                ),
                            )
                        }
                    }
                }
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        confirmButton = { Button(onClick = ::submit, enabled = name.isNotBlank()) { Text(stringResource(Res.string.action_create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}
