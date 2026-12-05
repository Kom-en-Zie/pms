package nl.komenzie.pms.app.manage

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.AccentFab
import nl.komenzie.pms.app.designsystem.AlertDialog
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.Button
import nl.komenzie.pms.app.designsystem.Card
import nl.komenzie.pms.app.designsystem.ConfirmDialog
import nl.komenzie.pms.app.designsystem.DropdownMenu
import nl.komenzie.pms.app.designsystem.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.EmptyState
import nl.komenzie.pms.app.designsystem.HorizontalDivider
import nl.komenzie.pms.app.designsystem.Icon
import nl.komenzie.pms.app.designsystem.IconButton
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.OutlinedTextField
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.designsystem.PmsTopBar
import nl.komenzie.pms.app.designsystem.PrimaryScrollableTabRow
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.Scaffold
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.Switch
import nl.komenzie.pms.app.designsystem.Tab
import nl.komenzie.pms.app.designsystem.Text
import nl.komenzie.pms.app.designsystem.TextButton
import nl.komenzie.pms.app.designsystem.formatDate
import nl.komenzie.pms.app.designsystem.formatSize
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.stageColor
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.navigation.Tab
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_archive
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_create
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_move_down
import nl.komenzie.pms.app.resources.action_move_up
import nl.komenzie.pms.app.resources.action_remove
import nl.komenzie.pms.app.resources.action_rename
import nl.komenzie.pms.app.resources.action_restore
import nl.komenzie.pms.app.resources.action_unarchive
import nl.komenzie.pms.app.resources.archived
import nl.komenzie.pms.app.resources.attachment_delete_permanently
import nl.komenzie.pms.app.resources.attachment_delete_permanently_confirm
import nl.komenzie.pms.app.resources.attachment_delete_permanently_title
import nl.komenzie.pms.app.resources.category_CANCELLED
import nl.komenzie.pms.app.resources.category_DONE
import nl.komenzie.pms.app.resources.category_IN_PROGRESS
import nl.komenzie.pms.app.resources.category_NOT_STARTED
import nl.komenzie.pms.app.resources.days
import nl.komenzie.pms.app.resources.files_deleted_by
import nl.komenzie.pms.app.resources.files_empty
import nl.komenzie.pms.app.resources.files_purge_after
import nl.komenzie.pms.app.resources.grant_add
import nl.komenzie.pms.app.resources.grant_everyone
import nl.komenzie.pms.app.resources.grant_inherited
import nl.komenzie.pms.app.resources.grant_pick
import nl.komenzie.pms.app.resources.manage_access
import nl.komenzie.pms.app.resources.manage_archive_space
import nl.komenzie.pms.app.resources.manage_delete_space
import nl.komenzie.pms.app.resources.manage_delete_space_confirm
import nl.komenzie.pms.app.resources.manage_files
import nl.komenzie.pms.app.resources.manage_general
import nl.komenzie.pms.app.resources.manage_properties
import nl.komenzie.pms.app.resources.manage_settings
import nl.komenzie.pms.app.resources.manage_workflows
import nl.komenzie.pms.app.resources.name
import nl.komenzie.pms.app.resources.nav_settings
import nl.komenzie.pms.app.resources.org_name
import nl.komenzie.pms.app.resources.permission_comment
import nl.komenzie.pms.app.resources.permission_edit
import nl.komenzie.pms.app.resources.permission_manage
import nl.komenzie.pms.app.resources.permission_view
import nl.komenzie.pms.app.resources.property_all_lists
import nl.komenzie.pms.app.resources.property_new
import nl.komenzie.pms.app.resources.property_option_add
import nl.komenzie.pms.app.resources.property_options
import nl.komenzie.pms.app.resources.property_type
import nl.komenzie.pms.app.resources.setting_default_workflow
import nl.komenzie.pms.app.resources.setting_inherited
import nl.komenzie.pms.app.resources.setting_reset
import nl.komenzie.pms.app.resources.setting_week_start
import nl.komenzie.pms.app.resources.stage_delete_move_to
import nl.komenzie.pms.app.resources.stage_new
import nl.komenzie.pms.app.resources.task_description_empty
import nl.komenzie.pms.app.resources.type_ATTACHMENTS
import nl.komenzie.pms.app.resources.type_CHECKBOX
import nl.komenzie.pms.app.resources.type_DATE
import nl.komenzie.pms.app.resources.type_DATE_TIME
import nl.komenzie.pms.app.resources.type_EMAIL
import nl.komenzie.pms.app.resources.type_MULTI_SELECT
import nl.komenzie.pms.app.resources.type_NUMBER
import nl.komenzie.pms.app.resources.type_PHONE
import nl.komenzie.pms.app.resources.type_RICH_TEXT
import nl.komenzie.pms.app.resources.type_SELECT
import nl.komenzie.pms.app.resources.type_TEXT
import nl.komenzie.pms.app.resources.type_URL
import nl.komenzie.pms.app.resources.type_USERS
import nl.komenzie.pms.app.resources.workflow_inherited
import nl.komenzie.pms.app.resources.workflow_new
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.NameDialog
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.app.tasks.EditableRichText
import nl.komenzie.pms.shared.access.CreateGrantRequest
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.SpaceAccessDto
import nl.komenzie.pms.shared.access.SpaceGrantDto
import nl.komenzie.pms.shared.access.UpdateGrantRequest
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.MoveRequest
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.DeletedAttachmentDto
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.CreateOptionRequest
import nl.komenzie.pms.shared.property.CreatePropertyRequest
import nl.komenzie.pms.shared.property.OptionInput
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.UpdatePropertyRequest
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.space.SpaceSettingsDto
import nl.komenzie.pms.shared.space.UpdateSpaceRequest
import nl.komenzie.pms.shared.workflow.CreateStageRequest
import nl.komenzie.pms.shared.workflow.CreateWorkflowRequest
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.StageInput
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateWorkflowRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

private class ManageModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val spaces = spacesResource(graph, scope)
    val access = Resource(graph, scope, "grants:$id") { api.get<SpaceAccessDto>(ApiPaths.spaceGrants(id)) }
    val groups = Resource(graph, scope, "groups") { api.get<List<DirectoryGroupDto>>(ApiPaths.DIRECTORY_GROUPS) }
    val workflows = Resource(graph, scope, "workflows:$id") { api.get<List<WorkflowDto>>(ApiPaths.spaceWorkflows(id)) }
    val properties =
        Resource(graph, scope, "properties:$id") {
            api.get<List<PropertyDefinitionDto>>(ApiPaths.spaceProperties(id) + "?includeArchived=true")
        }
    val settings = Resource(graph, scope, "settings:$id") { api.get<SpaceSettingsDto>(ApiPaths.spaceSettings(id)) }
    val deleted = Resource(graph, scope, "deleted:$id") { api.get<List<DeletedAttachmentDto>>(ApiPaths.spaceDeletedAttachments(id)) }

    init {
        scope.launch { graph.changes(EntityType.SPACE_GRANT, EntityType.DIRECTORY_GROUP).collect { access.refresh() } }
        scope.launch { graph.changes(EntityType.WORKFLOW).collect { workflows.refresh() } }
        scope.launch { graph.changes(EntityType.PROPERTY_DEFINITION).collect { properties.refresh() } }
        scope.launch { graph.changes(EntityType.SPACE_SETTING).collect { settings.refresh() } }
        scope.launch { graph.changes(EntityType.ATTACHMENT) { it.spaceId == id }.collect { deleted.refresh() } }
    }

    fun updateSpace(request: UpdateSpaceRequest) =
        graph.launchAttempt {
            api.patch<UpdateSpaceRequest, SpaceDto>(ApiPaths.space(id), request)
            spaces.refresh()
        }

    fun deleteSpace() =
        graph.launchAttempt {
            val parent = spaces.value?.firstOrNull { it.id == id }?.parentId ?: WellKnownIds.GLOBAL_SPACE
            api.call("DELETE", ApiPaths.space(id))
            spaces.refresh()
            graph.navigator.selectSpace(parent, Tab.HOME)
        }

    fun grant(
        principal: Principal,
        level: PermissionLevel,
    ) = graph.launchAttempt {
        api.post<CreateGrantRequest, SpaceGrantDto>(ApiPaths.spaceGrants(id), CreateGrantRequest(principal, level))
        access.refresh()
    }

    fun changeGrant(
        grant: SpaceGrantDto,
        level: PermissionLevel,
    ) {
        access.update { a -> a.copy(grants = a.grants.map { if (it.id == grant.id) it.copy(level = level) else it }) }
        graph.launchAttempt { api.patch<UpdateGrantRequest, SpaceGrantDto>(ApiPaths.spaceGrant(id, grant.id), UpdateGrantRequest(level)) }
    }

    fun removeGrant(grant: SpaceGrantDto) {
        access.update { a -> a.copy(grants = a.grants.filter { it.id != grant.id }) }
        graph.launchAttempt { api.call("DELETE", ApiPaths.spaceGrant(id, grant.id)) }
    }

    private fun saveWorkflow(block: suspend () -> WorkflowDto) =
        graph.launchAttempt {
            val updated = block()
            workflows.update { all ->
                if (all.any { it.id == updated.id }) {
                    all.map {
                        if (it.id ==
                            updated.id
                        ) {
                            updated
                        } else {
                            it
                        }
                    }
                } else {
                    all + updated
                }
            }
        }

    fun createWorkflow(name: String) =
        saveWorkflow {
            api.post<CreateWorkflowRequest, WorkflowDto>(
                ApiPaths.spaceWorkflows(id),
                CreateWorkflowRequest(
                    name,
                    stages =
                        listOf(
                            StageInput("Te doen", StageCategory.NOT_STARTED),
                            StageInput("Bezig", StageCategory.IN_PROGRESS),
                            StageInput("Klaar", StageCategory.DONE),
                        ),
                ),
            )
        }

    fun renameWorkflow(
        workflow: WorkflowDto,
        name: String,
    ) = saveWorkflow { api.patch(ApiPaths.workflow(workflow.id), UpdateWorkflowRequest(name = name)) }

    fun addStage(
        workflow: WorkflowDto,
        name: String,
    ) = saveWorkflow { api.post(ApiPaths.workflowStages(workflow.id), CreateStageRequest(name, StageCategory.IN_PROGRESS)) }

    fun updateStage(
        workflow: WorkflowDto,
        stage: StageDto,
        request: UpdateStageRequest,
    ) = saveWorkflow { api.patch(ApiPaths.workflowStage(workflow.id, stage.id), request) }

    fun moveStage(
        workflow: WorkflowDto,
        stage: StageDto,
        up: Boolean,
    ) {
        val sorted = workflow.stages.sortedBy { it.position }
        val index = sorted.indexOf(stage)
        val placement =
            when {
                up && index <= 1 -> Placement.Start
                up -> Placement.After(sorted[index - 2].id)
                index >= sorted.size - 1 -> return
                else -> Placement.After(sorted[index + 1].id)
            }
        if (up && index == 0) return
        saveWorkflow { api.post(ApiPaths.workflowStageMove(workflow.id, stage.id), MoveRequest(placement)) }
    }

    fun deleteStage(
        workflow: WorkflowDto,
        stage: StageDto,
        moveTo: StageDto,
    ) = saveWorkflow { api.deleteWithResult(ApiPaths.workflowStage(workflow.id, stage.id) + "?moveTasksTo=${moveTo.id}") }

    fun createProperty(request: CreatePropertyRequest) =
        graph.launchAttempt {
            val created = api.post<CreatePropertyRequest, PropertyDefinitionDto>(ApiPaths.spaceProperties(id), request)
            properties.update { it + created }
        }

    fun updateProperty(
        property: PropertyDefinitionDto,
        request: UpdatePropertyRequest,
    ) = graph.launchAttempt {
        val updated = api.patch<UpdatePropertyRequest, PropertyDefinitionDto>(ApiPaths.property(property.id), request)
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }

    fun addOption(
        property: PropertyDefinitionDto,
        label: String,
    ) = graph.launchAttempt {
        val updated =
            api.post<CreateOptionRequest, PropertyDefinitionDto>(
                ApiPaths.propertyOptions(property.id),
                CreateOptionRequest(label),
            )
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }

    fun deleteOption(
        property: PropertyDefinitionDto,
        optionId: Uuid,
    ) = graph.launchAttempt {
        val updated = api.deleteWithResult<PropertyDefinitionDto>(ApiPaths.propertyOption(property.id, optionId))
        properties.update { all -> all.map { if (it.id == updated.id) updated else it } }
    }

    fun putSetting(
        key: String,
        value: JsonElement,
    ) = graph.launchAttempt { settings.set(api.put<JsonElement, SpaceSettingsDto>(ApiPaths.spaceSetting(id, key), value)) }

    fun resetSetting(key: String) =
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.spaceSetting(id, key))
            settings.refresh()
        }

    fun restore(file: DeletedAttachmentDto) {
        deleted.update { all -> all.filter { it.attachment.id != file.attachment.id } }
        graph.launchAttempt { api.post<Unit?, AttachmentDto>(ApiPaths.attachmentRestore(file.attachment.id), null) }
    }

    fun purge(file: DeletedAttachmentDto) {
        deleted.update { all -> all.filter { it.attachment.id != file.attachment.id } }
        graph.launchAttempt { api.call("DELETE", ApiPaths.attachmentPermanently(file.attachment.id)) }
    }
}

private enum class ManageTab(
    val label: StringResource,
) {
    GENERAL(Res.string.manage_general),
    ACCESS(Res.string.manage_access),
    WORKFLOWS(Res.string.manage_workflows),
    PROPERTIES(Res.string.manage_properties),
    SETTINGS(Res.string.manage_settings),
    FILES(Res.string.manage_files),
}

@Composable
fun ManageSpaceScreen(id: Uuid) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { ManageModel(graph, id, it) }
    val spaces by model.spaces.state.collectAsState()
    val space = spaces.valueOrNull?.firstOrNull { it.id == id }
    var tab by rememberSaveable(id) { mutableStateOf(ManageTab.GENERAL) }
    val tabs = ManageTab.entries

    Scaffold(
        topBar = { PmsCenteredTopBar(stringResource(Res.string.nav_settings)) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = tabs.indexOf(tab).coerceAtLeast(0)) {
                tabs.forEach { option ->
                    Tab(selected = tab == option, onClick = { tab = option }, text = { Text(stringResource(option.label)) })
                }
            }
            AnimatedContent(tab, transitionSpec = {
                fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast())
            }, modifier = Modifier.fillMaxSize()) { current ->
                when (current) {
                    ManageTab.GENERAL -> space?.let { GeneralTab(it, model) }
                    ManageTab.ACCESS -> AccessTab(model)
                    ManageTab.WORKFLOWS -> WorkflowsTab(model)
                    ManageTab.PROPERTIES -> PropertiesTab(model)
                    ManageTab.SETTINGS -> SettingsTab(model)
                    ManageTab.FILES -> FilesTab(model)
                }
            }
        }
    }
}

// --- General ---------------------------------------------------------------------------------

@Composable
private fun GeneralTab(
    space: SpaceDto,
    model: ManageModel,
) {
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    // The global space is Kom en Zie itself: it keeps its name and can't be archived or deleted.
    val global = space.kind == SpaceKind.GLOBAL
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Column(Modifier.widthIn(max = ReadableWidth), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (global) stringResource(Res.string.org_name) else space.name,
                        style = PmsTheme.type.heading,
                        modifier = Modifier.weight(1f),
                    )
                    if (!global) {
                        IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, stringResource(Res.string.action_rename)) }
                    }
                }
                EditableRichText(
                    text = space.description,
                    placeholder = stringResource(Res.string.task_description_empty),
                    canEdit = true,
                    onSave = { model.updateSpace(UpdateSpaceRequest(description = it)) },
                    onOpenAttachment = { model.graph.platform.openInNewTab(model.graph.api.contentUrl(it)) },
                )
                if (!global) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.manage_archive_space), modifier = Modifier.weight(1f))
                        Switch(space.archivedAt != null, onCheckedChange = { model.updateSpace(UpdateSpaceRequest(archived = it)) })
                    }
                    TextButton(onClick = { deleting = true }, destructive = true) {
                        Icon(PmsIcons.Delete, null, Modifier.size(20.dp))
                        Text(stringResource(Res.string.manage_delete_space))
                    }
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), space.name, onDismiss = {
            renaming = false
        }) { model.updateSpace(UpdateSpaceRequest(name = it)) }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(Res.string.manage_delete_space),
            stringResource(Res.string.manage_delete_space_confirm),
            stringResource(Res.string.action_delete),
            onConfirm = model::deleteSpace,
            onDismiss = { deleting = false },
        )
    }
}

// --- Access ----------------------------------------------------------------------------------

@Composable
private fun levelLabel(level: PermissionLevel) =
    stringResource(
        when (level) {
            PermissionLevel.VIEW -> Res.string.permission_view
            PermissionLevel.COMMENT -> Res.string.permission_comment
            PermissionLevel.EDIT -> Res.string.permission_edit
            PermissionLevel.MANAGE -> Res.string.permission_manage
        },
    )

@Composable
private fun principalName(
    grant: SpaceGrantDto,
    model: ManageModel,
): String =
    when (val principal = grant.principal) {
        is Principal.User -> grant.user?.displayName ?: model.graph.users.name(principal.userId)
        is Principal.Group -> grant.group?.name ?: "?"
        Principal.AllUsers -> stringResource(Res.string.grant_everyone)
    }

@Composable
private fun AccessTab(model: ManageModel) {
    val access by model.access.state.collectAsState()
    val groups by model.groups.state.collectAsState()
    val users by model.graph.users.users
        .collectAsState()
    var query by remember { mutableStateOf("") }
    val everyone = stringResource(Res.string.grant_everyone)
    val candidates: List<Pair<String, Principal>> =
        remember(query, users, groups) {
            if (query.isBlank()) {
                emptyList()
            } else {
                (
                    listOf(everyone to (Principal.AllUsers as Principal)) +
                        users.values.map { it.displayName to Principal.User(it.id) } +
                        groups.valueOrNull.orEmpty().map { it.name to Principal.Group(it.id) }
                ).filter { it.first.contains(query.trim(), ignoreCase = true) }
                    .take(8)
            }
        }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item(key = "add") {
            Column(Modifier.widthIn(max = ReadableWidth)) {
                SectionHeader(stringResource(Res.string.grant_add))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(PmsIcons.Person, null) },
                    placeholder = { Text(stringResource(Res.string.grant_pick)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(Modifier.animateContentSize(Motion.fast())) {
                    candidates.forEach { (label, principal) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    model.grant(principal, PermissionLevel.VIEW)
                                    query = ""
                                }.heightIn(min = 48.dp)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (principal is Principal.User) Avatar(label, 24.dp) else Icon(PmsIcons.Group, null)
                            Spacer(Modifier.width(12.dp))
                            Text(label)
                        }
                    }
                }
            }
        }
        val current = access.valueOrNull
        items(
            current?.grants.orEmpty(),
            key = { it.id.toString() },
        ) { grant -> GrantRow(grant, model, editable = true, Modifier.animateItem()) }
        if (!current?.inherited.isNullOrEmpty()) {
            item(key = "inherited") { SectionHeader(stringResource(Res.string.grant_inherited)) }
            items(current.inherited, key = { "i-${it.id}" }) { grant -> GrantRow(grant, model, editable = false, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun GrantRow(
    grant: SpaceGrantDto,
    model: ManageModel,
    editable: Boolean,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val name = principalName(grant, model)
    Row(modifier.widthIn(max = ReadableWidth).fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (grant.principal is Principal.User) Avatar(name, 32.dp) else Icon(PmsIcons.Group, null, Modifier.size(32.dp))
        Spacer(Modifier.width(12.dp))
        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box {
            TextButton(onClick = { menu = true }, enabled = editable) { Text(levelLabel(grant.level)) }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                PermissionLevel.entries.forEach { level ->
                    DropdownMenuItem(text = { Text(levelLabel(level)) }, onClick = {
                        menu = false
                        model.changeGrant(grant, level)
                    })
                }
                DropdownMenuItem(text = {
                    Text(
                        stringResource(Res.string.action_remove),
                        color = PmsTheme.colors.error,
                    )
                }, onClick = {
                    menu = false
                    model.removeGrant(grant)
                })
            }
        }
    }
}

// --- Workflows -------------------------------------------------------------------------------

@Composable
private fun categoryLabel(category: StageCategory) =
    stringResource(
        when (category) {
            StageCategory.NOT_STARTED -> Res.string.category_NOT_STARTED
            StageCategory.IN_PROGRESS -> Res.string.category_IN_PROGRESS
            StageCategory.DONE -> Res.string.category_DONE
            StageCategory.CANCELLED -> Res.string.category_CANCELLED
        },
    )

@Composable
private fun WorkflowsTab(model: ManageModel) {
    val workflows by model.workflows.state.collectAsState()
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(workflows.valueOrNull.orEmpty(), key = { it.id.toString() }) { workflow ->
                WorkflowCard(
                    workflow,
                    workflow.ownerSpaceId == model.id,
                    model,
                    Modifier.animateItem(),
                )
            }
        }
        AccentFab(
            stringResource(Res.string.workflow_new),
            PmsIcons.Add,
            onClick = { creating = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (creating) NameDialog(stringResource(Res.string.workflow_new), onDismiss = { creating = false }, onConfirm = model::createWorkflow)
}

@Composable
private fun WorkflowCard(
    workflow: WorkflowDto,
    own: Boolean,
    model: ManageModel,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StageDto?>(null) }
    val rotation by animateFloatAsState(if (open) 0f else -90f, Motion.fast())
    Card(modifier.widthIn(max = ReadableWidth).fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(workflow.name, style = PmsTheme.type.subheading)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    workflow.stages.forEach { Box(Modifier.size(10.dp).clip(CircleShape).background(stageColor(it.color, it.category))) }
                }
            }
            if (!own) {
                Text(
                    stringResource(Res.string.workflow_inherited),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
            if (own) IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, null) }
        }
        AnimatedVisibility(
            open,
            enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
            exit =
                shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                workflow.stages.forEach { stage -> StageRow(workflow, stage, own, model, onDelete = { deleting = stage }) }
                if (own) {
                    var name by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.stage_new)) },
                        leadingIcon = { Icon(PmsIcons.Add, null) },
                        modifier =
                            Modifier.fillMaxWidth().padding(vertical = 8.dp).onEnter {
                                if (name.isNotBlank()) {
                                    model.addStage(workflow, name.trim())
                                    name = ""
                                }
                            },
                    )
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), workflow.name, onDismiss = {
            renaming = false
        }) { model.renameWorkflow(workflow, it) }
    }
    deleting?.let { stage ->
        var target by remember { mutableStateOf(workflow.stages.firstOrNull { it.id != stage.id }) }
        var menu by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stage.name) },
            text = {
                Column {
                    Text(stringResource(Res.string.stage_delete_move_to))
                    Box {
                        TextButton(onClick = { menu = true }) { Text(target?.name ?: "") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            workflow.stages.filter { it.id != stage.id }.forEach { option ->
                                DropdownMenuItem(text = { Text(option.name) }, onClick = {
                                    target = option
                                    menu = false
                                })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    target?.let { model.deleteStage(workflow, stage, it) }
                    deleting = null
                }) { Text(stringResource(Res.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
}

@Composable
private fun StageRow(
    workflow: WorkflowDto,
    stage: StageDto,
    own: Boolean,
    model: ManageModel,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(stageColor(stage.color, stage.category)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stage.name)
            Text(
                categoryLabel(stage.category),
                style = PmsTheme.type.caption,
                color = PmsTheme.colors.contentSubtle,
            )
        }
        if (own) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = {
                        Text(
                            stringResource(Res.string.name),
                        )
                    }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = {
                        menu = false
                        renaming = true
                    })
                    StageCategory.entries.filter { it != stage.category }.forEach { category ->
                        DropdownMenuItem(text = { Text(categoryLabel(category)) }, onClick = {
                            menu = false
                            model.updateStage(workflow, stage, UpdateStageRequest(category = category))
                        })
                    }
                    DropdownMenuItem(text = { Text(stringResource(Res.string.action_move_up)) }, onClick = {
                        menu = false
                        model.moveStage(workflow, stage, up = true)
                    })
                    DropdownMenuItem(text = { Text(stringResource(Res.string.action_move_down)) }, onClick = {
                        menu = false
                        model.moveStage(workflow, stage, up = false)
                    })
                    DropdownMenuItem(text = {
                        Text(
                            stringResource(Res.string.action_delete),
                            color = PmsTheme.colors.error,
                        )
                    }, onClick = {
                        menu = false
                        onDelete()
                    })
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), stage.name, onDismiss = {
            renaming = false
        }) { model.updateStage(workflow, stage, UpdateStageRequest(name = it)) }
    }
}

// --- Properties ------------------------------------------------------------------------------

@Composable
private fun typeLabel(type: PropertyType) =
    stringResource(
        when (type) {
            PropertyType.TEXT -> Res.string.type_TEXT
            PropertyType.RICH_TEXT -> Res.string.type_RICH_TEXT
            PropertyType.NUMBER -> Res.string.type_NUMBER
            PropertyType.CHECKBOX -> Res.string.type_CHECKBOX
            PropertyType.DATE -> Res.string.type_DATE
            PropertyType.DATE_TIME -> Res.string.type_DATE_TIME
            PropertyType.SELECT -> Res.string.type_SELECT
            PropertyType.MULTI_SELECT -> Res.string.type_MULTI_SELECT
            PropertyType.USERS -> Res.string.type_USERS
            PropertyType.URL -> Res.string.type_URL
            PropertyType.EMAIL -> Res.string.type_EMAIL
            PropertyType.PHONE -> Res.string.type_PHONE
            PropertyType.ATTACHMENTS -> Res.string.type_ATTACHMENTS
        },
    )

@Composable
private fun PropertiesTab(model: ManageModel) {
    val properties by model.properties.state.collectAsState()
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(properties.valueOrNull.orEmpty(), key = { it.id.toString() }) { property ->
                PropertyCard(
                    property,
                    property.ownerSpaceId == model.id,
                    model,
                    Modifier.animateItem(),
                )
            }
        }
        AccentFab(
            stringResource(Res.string.property_new),
            PmsIcons.Add,
            onClick = { creating = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (creating) NewPropertyDialog(onDismiss = { creating = false }, onCreate = model::createProperty)
}

@Composable
private fun PropertyCard(
    property: PropertyDefinitionDto,
    own: Boolean,
    model: ManageModel,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf(false) }
    val archived = property.archivedAt != null
    Card(modifier.widthIn(max = ReadableWidth).fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(property.name, style = PmsTheme.type.subheading)
                    Text(
                        typeLabel(property.type) + if (archived) " · " + stringResource(Res.string.archived) else "",
                        style = PmsTheme.type.bodySmall,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
                if (own) {
                    IconButton(onClick = { renaming = true }) { Icon(PmsIcons.Edit, null) }
                    TextButton(onClick = { model.updateProperty(property, UpdatePropertyRequest(archived = !archived)) }) {
                        Text(stringResource(if (archived) Res.string.action_unarchive else Res.string.action_archive))
                    }
                } else {
                    Text(
                        stringResource(Res.string.workflow_inherited),
                        style = PmsTheme.type.bodySmall,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.property_all_lists),
                    modifier = Modifier.weight(1f),
                    style = PmsTheme.type.body,
                )
                Switch(property.appliesToAllLists, onCheckedChange = {
                    model.updateProperty(property, UpdatePropertyRequest(appliesToAllLists = it))
                }, enabled = own)
            }
            if (property.type == PropertyType.SELECT || property.type == PropertyType.MULTI_SELECT) {
                property.options.forEach { option ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("• " + option.label, modifier = Modifier.weight(1f))
                        if (own) IconButton(onClick = { model.deleteOption(property, option.id) }) { Icon(PmsIcons.Close, null) }
                    }
                }
                if (own) {
                    var label by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.property_option_add)) },
                        modifier =
                            Modifier.fillMaxWidth().onEnter {
                                if (label.isNotBlank()) {
                                    model.addOption(property, label.trim())
                                    label = ""
                                }
                            },
                    )
                }
            }
        }
    }
    if (renaming) {
        NameDialog(stringResource(Res.string.name), property.name, onDismiss = {
            renaming = false
        }) { model.updateProperty(property, UpdatePropertyRequest(name = it)) }
    }
}

@Composable
private fun NewPropertyDialog(
    onDismiss: () -> Unit,
    onCreate: (CreatePropertyRequest) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(PropertyType.TEXT) }
    var all by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf("") }
    var typeMenu by remember { mutableStateOf(false) }
    val withOptions = type == PropertyType.SELECT || type == PropertyType.MULTI_SELECT
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.property_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = {
                    name = it
                }, singleLine = true, label = { Text(stringResource(Res.string.name)) }, modifier = Modifier.fillMaxWidth())
                Box {
                    TextButton(onClick = { typeMenu = true }) { Text(stringResource(Res.string.property_type) + ": " + typeLabel(type)) }
                    DropdownMenu(typeMenu, onDismissRequest = { typeMenu = false }) {
                        PropertyType.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(typeLabel(option)) }, onClick = {
                                type = option
                                typeMenu = false
                            })
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.property_all_lists), modifier = Modifier.weight(1f))
                    Switch(all, onCheckedChange = { all = it })
                }
                AnimatedVisibility(withOptions) {
                    OutlinedTextField(value = options, onValueChange = {
                        options = it
                    }, minLines = 3, label = { Text(stringResource(Res.string.property_options)) }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onDismiss()
                    onCreate(
                        CreatePropertyRequest(
                            name = name.trim(),
                            type = type,
                            appliesToAllLists = all,
                            options =
                                if (withOptions) {
                                    options
                                        .lines()
                                        .map {
                                            it.trim()
                                        }.filter { it.isNotEmpty() }
                                        .distinct()
                                        .map {
                                            OptionInput(
                                                it,
                                            )
                                        }
                                } else {
                                    emptyList()
                                },
                        ),
                    )
                },
            ) { Text(stringResource(Res.string.action_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

// --- Settings --------------------------------------------------------------------------------

@Composable
private fun SettingsTab(model: ManageModel) {
    val settings by model.settings.state.collectAsState()
    val workflows by model.workflows.state.collectAsState()
    val days = stringArrayResource(Res.array.days)
    val current = settings.valueOrNull ?: return

    fun effective(key: String) = current.effective.firstOrNull { it.key == key }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Column(Modifier.widthIn(max = ReadableWidth)) {
                val workflowSetting = effective(SpaceSettings.DEFAULT_WORKFLOW.key)
                val workflowId = (workflowSetting?.value as? JsonPrimitive)?.contentOrNull?.let { Uuid.parseOrNull(it) }
                SettingRow(
                    label = stringResource(Res.string.setting_default_workflow),
                    value = workflows.valueOrNull?.firstOrNull { it.id == workflowId }?.name ?: "—",
                    inherited = workflowSetting?.sourceSpaceId != model.id,
                    options = workflows.valueOrNull.orEmpty().map { it.name to JsonPrimitive(it.id.toString()) },
                    onSelect = { model.putSetting(SpaceSettings.DEFAULT_WORKFLOW.key, it) },
                    onReset = { model.resetSetting(SpaceSettings.DEFAULT_WORKFLOW.key) },
                )
                val weekSetting = effective(SpaceSettings.WEEK_STARTS_ON.key)
                val day = (weekSetting?.value as? JsonPrimitive)?.contentOrNull?.let { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
                SettingRow(
                    label = stringResource(Res.string.setting_week_start),
                    value = day?.let { d -> days.getOrElse(d.ordinal) { d.name } } ?: "—",
                    inherited = weekSetting?.sourceSpaceId != model.id,
                    options = DayOfWeek.entries.map { d -> days.getOrElse(d.ordinal) { d.name } to JsonPrimitive(d.name) },
                    onSelect = { model.putSetting(SpaceSettings.WEEK_STARTS_ON.key, it) },
                    onReset = { model.resetSetting(SpaceSettings.WEEK_STARTS_ON.key) },
                )
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String,
    inherited: Boolean,
    options: List<Pair<String, JsonElement>>,
    onSelect: (JsonElement) -> Unit,
    onReset: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (inherited) {
                Text(
                    stringResource(Res.string.setting_inherited),
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
        }
        Box {
            TextButton(onClick = { menu = true }) { Text(value) }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                options.forEach { (text, json) ->
                    DropdownMenuItem(text = { Text(text) }, onClick = {
                        menu = false
                        onSelect(json)
                    })
                }
                if (!inherited) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.setting_reset)) }, onClick = {
                        menu = false
                        onReset()
                    })
                }
            }
        }
    }
}

// --- Deleted files ---------------------------------------------------------------------------

@Composable
private fun FilesTab(model: ManageModel) {
    val deleted by model.deleted.state.collectAsState()
    var purging by remember { mutableStateOf<DeletedAttachmentDto?>(null) }
    val all = deleted.valueOrNull.orEmpty()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        if (all.isEmpty()) item { EmptyState(stringResource(Res.string.files_empty)) }
        items(all, key = { it.attachment.id.toString() }) { file ->
            Row(
                Modifier
                    .widthIn(
                        max = ReadableWidth,
                    ).fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .animateItem(Motion.fast(), Motion.placement, Motion.fast()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(PmsIcons.File, null, tint = PmsTheme.colors.contentSubtle)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.attachment.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        formatSize(file.attachment.sizeBytes) + " · " +
                            stringResource(Res.string.files_deleted_by, model.graph.users.name(file.deletedBy)) +
                            " · " +
                            stringResource(
                                Res.string.files_purge_after,
                                formatDate(file.purgeAfter.toLocalDateTime(TimeZone.currentSystemDefault()).date),
                            ),
                        style = PmsTheme.type.caption,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
                TextButton(onClick = { model.restore(file) }) { Text(stringResource(Res.string.action_restore)) }
                IconButton(onClick = {
                    purging = file
                }) {
                    Icon(
                        PmsIcons.Delete,
                        stringResource(Res.string.attachment_delete_permanently),
                        tint = PmsTheme.colors.error,
                    )
                }
            }
        }
    }
    purging?.let { file ->
        ConfirmDialog(
            stringResource(Res.string.attachment_delete_permanently_title),
            file.attachment.fileName + "\n\n" + stringResource(Res.string.attachment_delete_permanently_confirm),
            stringResource(Res.string.attachment_delete_permanently),
            onConfirm = { model.purge(file) },
            onDismiss = { purging = null },
        )
    }
}
