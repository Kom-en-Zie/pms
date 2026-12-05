package nl.komenzie.pms.app.tasks

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.PmsTopBar
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.overlay.ConfirmDialog
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenu
import nl.komenzie.pms.app.designsystem.overlay.DropdownMenuItem
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.task_archive
import nl.komenzie.pms.app.resources.task_comments
import nl.komenzie.pms.app.resources.task_delete
import nl.komenzie.pms.app.resources.task_delete_confirm
import nl.komenzie.pms.app.resources.task_number
import nl.komenzie.pms.app.resources.task_unwatch
import nl.komenzie.pms.app.resources.task_watch
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.app.tasks.comments.CommentsSection
import nl.komenzie.pms.app.tasks.header.TaskChips
import nl.komenzie.pms.app.tasks.header.TitleField
import nl.komenzie.pms.app.tasks.sections.ActivitySection
import nl.komenzie.pms.app.tasks.sections.AttachmentsSection
import nl.komenzie.pms.app.tasks.sections.DescriptionSection
import nl.komenzie.pms.app.tasks.sections.PropertiesSection
import nl.komenzie.pms.app.tasks.sections.RelationsSection
import nl.komenzie.pms.app.tasks.sections.SubtasksSection
import nl.komenzie.pms.shared.access.PermissionLevel
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskScreen(
    id: Uuid,
    inPane: Boolean,
) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { TaskModel(graph, id, it) }
    val spaces = rememberModel { spacesResource(graph, it) }
    val load by model.task.state.collectAsState()
    val list by model.list.state.collectAsState()
    val spaceList by spaces.state.collectAsState()
    val level = spaceList.valueOrNull?.firstOrNull { it.id == list.valueOrNull?.spaceId }?.myPermission
    val canEdit = level?.includes(PermissionLevel.EDIT) == true
    val canComment = level?.includes(PermissionLevel.COMMENT) == true
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val task = load.valueOrNull
    val watching = task?.watcherIds?.contains(graph.me.user.id) == true

    Scaffold(
        containerColor = if (inPane) Color.Transparent else PmsTheme.colors.background,
        topBar = {
            PmsTopBar(
                title = task?.let { stringResource(Res.string.task_number, it.number.toInt()) } ?: "",
                subtitle = list.valueOrNull?.name,
                onBack = graph.navigator::back,
            ) {
                IconButton(onClick = model::toggleWatching) {
                    Icon(
                        PmsIcons.Watch,
                        stringResource(if (watching) Res.string.task_unwatch else Res.string.task_watch),
                        tint = if (watching) PmsTheme.colors.contentEmphasis else PmsTheme.colors.contentSubtle,
                    )
                }
                if (canEdit) {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.task_archive),
                                )
                            }, leadingIcon = { Icon(PmsIcons.Archive, null) }, onClick = {
                                menu = false
                                model.archive()
                            })
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.task_delete),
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
        LoadContent(load, model.task::refresh, Modifier.padding(padding)) { current ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                item(key = "title") { TitleField(current.title, canEdit, model::rename) }
                item(key = "chips") { TaskChips(current, canEdit, model) }
                item(key = "description") { DescriptionSection(current.description, canEdit, model) }
                item(key = "properties") { PropertiesSection(current, canEdit, model) }
                item(key = "subtasks") { SubtasksSection(canEdit, model) }
                item(key = "attachments") { AttachmentsSection(canEdit, level == PermissionLevel.MANAGE, model) }
                item(key = "relations") { RelationsSection(canEdit, model) }
                item(key = "comments-header") { SectionHeader(stringResource(Res.string.task_comments)) }
                item(key = "comments") { CommentsSection(canComment, level == PermissionLevel.MANAGE, model) }
                item(key = "activity") { ActivitySection(model) }
            }
        }
    }
    if (deleting) {
        ConfirmDialog(
            stringResource(Res.string.task_delete),
            stringResource(Res.string.task_delete_confirm),
            stringResource(Res.string.action_delete),
            onConfirm = model::delete,
            onDismiss = { deleting = false },
        )
    }
}
