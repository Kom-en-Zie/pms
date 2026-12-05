package nl.komenzie.pms.app.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.AvatarStack
import nl.komenzie.pms.app.designsystem.ConfirmDialog
import nl.komenzie.pms.app.designsystem.DateChip
import nl.komenzie.pms.app.designsystem.LoadContent
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.PmsTopBar
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.formatRelative
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.onEscape
import nl.komenzie.pms.app.designsystem.priorityColor
import nl.komenzie.pms.app.designsystem.priorityLabel
import nl.komenzie.pms.app.lists.QuickAdd
import nl.komenzie.pms.app.lists.StageMenu
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_edit
import nl.komenzie.pms.app.resources.action_save
import nl.komenzie.pms.app.resources.activity_assignee_added
import nl.komenzie.pms.app.resources.activity_assignee_removed
import nl.komenzie.pms.app.resources.activity_moved
import nl.komenzie.pms.app.resources.activity_other
import nl.komenzie.pms.app.resources.activity_property_changed
import nl.komenzie.pms.app.resources.activity_stage_changed
import nl.komenzie.pms.app.resources.activity_task_created
import nl.komenzie.pms.app.resources.priority_none
import nl.komenzie.pms.app.resources.task_activity
import nl.komenzie.pms.app.resources.task_archive
import nl.komenzie.pms.app.resources.task_assign
import nl.komenzie.pms.app.resources.task_comment_deleted
import nl.komenzie.pms.app.resources.task_comment_edited
import nl.komenzie.pms.app.resources.task_comment_hint
import nl.komenzie.pms.app.resources.task_comment_reply
import nl.komenzie.pms.app.resources.task_comment_send
import nl.komenzie.pms.app.resources.task_comments
import nl.komenzie.pms.app.resources.task_comments_empty
import nl.komenzie.pms.app.resources.task_delete
import nl.komenzie.pms.app.resources.task_delete_confirm
import nl.komenzie.pms.app.resources.task_description
import nl.komenzie.pms.app.resources.task_description_empty
import nl.komenzie.pms.app.resources.task_description_hint
import nl.komenzie.pms.app.resources.task_no_due
import nl.komenzie.pms.app.resources.task_number
import nl.komenzie.pms.app.resources.task_subtask_add
import nl.komenzie.pms.app.resources.task_subtasks
import nl.komenzie.pms.app.resources.task_unwatch
import nl.komenzie.pms.app.resources.task_watch
import nl.komenzie.pms.app.richtext.AsciiDocText
import nl.komenzie.pms.app.richtext.MentionTextField
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.spacesResource
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskPriority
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
        containerColor = if (inPane) Color.Transparent else MaterialTheme.colorScheme.surface,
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
                        tint = if (watching) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 48.dp),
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

/** The title as a borderless field: edit in place, Enter saves, Escape restores. */
@Composable
private fun TitleField(
    title: String,
    canEdit: Boolean,
    onRename: (String) -> Unit,
) {
    var text by remember(title) { mutableStateOf(title) }
    var focused by remember { mutableStateOf(false) }
    TextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        enabled = canEdit,
        textStyle = MaterialTheme.typography.headlineSmall,
        colors =
            TextFieldDefaults.colors(
                unfocusedContainerColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContainerColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
            ),
        modifier =
            Modifier
                .widthIn(max = ReadableWidth)
                .fillMaxWidth()
                .onFocusChanged {
                    if (focused && !it.isFocused) onRename(text.trim())
                    focused = it.isFocused
                }.onEnter { onRename(text.trim()) }
                .onEscape { text = title },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskChips(
    task: TaskDto,
    canEdit: Boolean,
    model: TaskModel,
) {
    val users by model.graph.users.users
        .collectAsState()
    val workflow by model.workflow.state.collectAsState()
    var priorityMenu by remember { mutableStateOf(false) }
    var assignMenu by remember { mutableStateOf(false) }
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).animateContentSize(Motion.fast()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StageMenu(
            workflow.valueOrNull?.stages?.firstOrNull {
                it.id == task.stageId
            },
            workflow.valueOrNull?.stages.orEmpty(),
            canEdit,
            model::setStage,
        )
        Box {
            AssistChip(
                onClick = { priorityMenu = true },
                enabled = canEdit,
                leadingIcon = {
                    Icon(
                        PmsIcons.Flag,
                        null,
                        Modifier.size(18.dp),
                        tint =
                            task.priority?.let { priorityColor(it) } ?: MaterialTheme.colorScheme.outline,
                    )
                },
                label = { Text(task.priority?.let { priorityLabel(it) } ?: stringResource(Res.string.priority_none)) },
            )
            DropdownMenu(priorityMenu, onDismissRequest = { priorityMenu = false }) {
                (TaskPriority.entries + null).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option?.let { priorityLabel(it) } ?: stringResource(Res.string.priority_none)) },
                        leadingIcon = {
                            Icon(
                                PmsIcons.Flag,
                                null,
                                tint =
                                    option?.let { priorityColor(it) } ?: MaterialTheme.colorScheme.outline,
                            )
                        },
                        onClick = {
                            priorityMenu = false
                            model.setPriority(option)
                        },
                    )
                }
            }
        }
        DateChip(task.dueDate, stringResource(Res.string.task_no_due), model::setDue, enabled = canEdit)
        Box {
            AssistChip(
                onClick = { assignMenu = true },
                enabled = canEdit,
                leadingIcon = { if (task.assigneeIds.isEmpty()) Icon(PmsIcons.Person, null, Modifier.size(18.dp)) },
                label = {
                    if (task.assigneeIds.isEmpty()) {
                        Text(stringResource(Res.string.task_assign))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AvatarStack(task.assigneeIds.map { model.graph.users.name(it) }, 20.dp)
                            if (task.assigneeIds.size == 1) Text(model.graph.users.name(task.assigneeIds.single()))
                        }
                    }
                },
            )
            DropdownMenu(assignMenu, onDismissRequest = { assignMenu = false }) {
                users.values.sortedBy { it.displayName.lowercase() }.forEach { user ->
                    DropdownMenuItem(
                        text = { Text(user.displayName) },
                        leadingIcon = { Avatar(user.displayName, 24.dp) },
                        trailingIcon = {
                            if (user.id in
                                task.assigneeIds
                            ) {
                                Icon(PmsIcons.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        // Stays open so several people can be (un)assigned quickly.
                        onClick = { model.toggleAssignee(user.id) },
                    )
                }
            }
        }
    }
}

/** An AsciiDoc text that is read until clicked, then edited; Ctrl+Enter saves, Escape cancels. */
@Composable
fun EditableRichText(
    text: String,
    placeholder: String,
    canEdit: Boolean,
    onSave: (String) -> Unit,
    onOpenAttachment: (Uuid) -> Unit,
    uploadForText: (suspend () -> String?)? = null,
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(editing) { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    Box(Modifier.widthIn(max = ReadableWidth).fillMaxWidth().animateContentSize(Motion.fast())) {
        if (editing) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            Column {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 4,
                    supportingText = { Text(stringResource(Res.string.task_description_hint)) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onEscape { editing = false }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown && event.key == Key.Enter &&
                                    (event.isCtrlPressed || event.isMetaPressed)
                                ) {
                                    editing = false
                                    onSave(draft.text)
                                    true
                                } else {
                                    false
                                }
                            },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (uploadForText != null) {
                        IconButton(onClick = {
                            scope.launch {
                                uploadForText()?.let { snippet ->
                                    val at = draft.selection.start
                                    draft =
                                        TextFieldValue(
                                            draft.text.substring(0, at) + snippet + draft.text.substring(at),
                                            TextRange(at + snippet.length),
                                        )
                                }
                            }
                        }) { Icon(PmsIcons.Attach, null) }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { editing = false }) { Text(stringResource(Res.string.action_cancel)) }
                    TextButton(onClick = {
                        editing = false
                        onSave(draft.text)
                    }) { Text(stringResource(Res.string.action_save)) }
                }
            }
        } else {
            Surface(
                onClick = { if (canEdit) editing = true },
                enabled = canEdit,
                color = Color.Transparent,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
                    if (text.isBlank()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        AsciiDocText(text, onOpenAttachment)
                    }
                }
            }
        }
    }
}

@Composable
private fun DescriptionSection(
    description: String,
    canEdit: Boolean,
    model: TaskModel,
) {
    SectionHeader(stringResource(Res.string.task_description))
    EditableRichText(
        text = description,
        placeholder = stringResource(Res.string.task_description_empty),
        canEdit = canEdit,
        onSave = model::setDescription,
        onOpenAttachment = model::openAttachment,
        uploadForText = model::uploadForText,
    )
}

@Composable
private fun SubtasksSection(
    canEdit: Boolean,
    model: TaskModel,
) {
    val subtasks by model.subtasks.state.collectAsState()
    val all =
        subtasks.valueOrNull.orEmpty().filter { it.archivedAt == null }.sortedWith(
            compareBy({ it.completedAt != null }, { it.position }),
        )
    if (all.isEmpty() && !canEdit) return
    SectionHeader(
        stringResource(Res.string.task_subtasks) + if (all.isNotEmpty()) "  ${all.count { it.completedAt != null }}/${all.size}" else "",
    )
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast())) {
        all.forEach { sub ->
            val done = sub.completedAt != null
            val fade by animateFloatAsState(if (done) 0.55f else 1f, Motion.fast())
            Row(
                Modifier.fillMaxWidth().clickable { model.openTask(sub.id) }.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(done, onCheckedChange = { model.toggleSubtask(sub) }, enabled = canEdit)
                Text(
                    sub.title,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = fade),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (canEdit) QuickAdd(stringResource(Res.string.task_subtask_add), Modifier.padding(top = 4.dp), model::addSubtask)
    }
}

// --- Comments --------------------------------------------------------------------------------

@Composable
private fun CommentsSection(
    canComment: Boolean,
    isManager: Boolean,
    model: TaskModel,
) {
    val comments by model.comments.state.collectAsState()
    val mentionable by model.mentionable.state.collectAsState()
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    var replyTo by remember { mutableStateOf<CommentDto?>(null) }
    val scope = rememberCoroutineScope()
    val all = comments.valueOrNull.orEmpty()
    val threads = all.filter { it.parentCommentId == null }
    val replies = all.filter { it.parentCommentId != null }.groupBy { it.parentCommentId }

    fun send() {
        if (draft.text.isBlank()) return
        model.comment(draft.text, replyTo?.id)
        draft = TextFieldValue("")
        replyTo = null
    }
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (all.isEmpty()) {
            Text(
                stringResource(Res.string.task_comments_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        threads.forEach { comment ->
            CommentView(comment, canComment, isManager, model, onReply = { replyTo = comment })
            replies[comment.id].orEmpty().forEach { reply ->
                Box(Modifier.padding(start = 40.dp)) { CommentView(reply, canComment, isManager, model, onReply = { replyTo = comment }) }
            }
        }
        if (canComment) {
            AnimatedVisibility(
                replyTo != null,
                enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
                exit =
                    shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.task_comment_reply) + ": " + model.graph.users.name(replyTo?.authorId),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { replyTo = null }) { Icon(PmsIcons.Close, null) }
                }
            }
            MentionTextField(
                value = draft,
                onValueChange = { draft = it },
                mentionable = mentionable.valueOrNull.orEmpty(),
                placeholder = stringResource(Res.string.task_comment_hint),
                onSubmit = ::send,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    scope.launch {
                        model.uploadForText()?.let { snippet ->
                            val at = draft.selection.start
                            draft =
                                TextFieldValue(
                                    draft.text.substring(0, at) + snippet + draft.text.substring(at),
                                    TextRange(at + snippet.length),
                                )
                        }
                    }
                }) { Icon(PmsIcons.Attach, null) }
                if (model.uploading.intValue > 0) LinearProgressIndicator(Modifier.width(96.dp))
                Spacer(Modifier.weight(1f))
                TextButton(onClick = ::send, enabled = draft.text.isNotBlank()) {
                    Icon(PmsIcons.Send, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.task_comment_send))
                }
            }
        }
    }
}

@Composable
private fun CommentView(
    comment: CommentDto,
    canComment: Boolean,
    isManager: Boolean,
    model: TaskModel,
    onReply: () -> Unit,
) {
    val mine = comment.authorId == model.graph.me.user.id
    var editing by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val author = model.graph.users.name(comment.authorId)
    Row {
        Avatar(author, 32.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(author, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Text(
                    formatRelative(comment.createdAt) +
                        if (comment.editedAt != null) " · " + stringResource(Res.string.task_comment_edited) else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (comment.deletedAt == null && canComment) {
                    Box {
                        IconButton(
                            onClick = { menu = true },
                            modifier = Modifier.size(32.dp),
                        ) { Icon(PmsIcons.More, null, Modifier.size(18.dp)) }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(Res.string.task_comment_reply)) }, onClick = {
                                menu = false
                                onReply()
                            })
                            if (mine) {
                                DropdownMenuItem(text = {
                                    Text(
                                        stringResource(Res.string.action_edit),
                                    )
                                }, leadingIcon = { Icon(PmsIcons.Edit, null) }, onClick = {
                                    menu = false
                                    editing = true
                                })
                            }
                            if (mine || isManager) {
                                DropdownMenuItem(text = {
                                    Text(
                                        stringResource(Res.string.action_delete),
                                    )
                                }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = {
                                    menu = false
                                    model.deleteComment(comment.id)
                                })
                            }
                        }
                    }
                }
            }
            when {
                comment.deletedAt != null -> {
                    Text(
                        stringResource(Res.string.task_comment_deleted),
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                editing -> {
                    var draft by remember { mutableStateOf(TextFieldValue(comment.body, TextRange(comment.body.length))) }
                    val mentionable by model.mentionable.state.collectAsState()
                    MentionTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        mentionable = mentionable.valueOrNull.orEmpty(),
                        placeholder = "",
                        onSubmit = {
                            editing = false
                            model.editComment(comment.id, draft.text)
                        },
                        modifier = Modifier.fillMaxWidth().onEscape { editing = false },
                    )
                    Row {
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { editing = false }) { Text(stringResource(Res.string.action_cancel)) }
                        TextButton(onClick = {
                            editing = false
                            model.editComment(comment.id, draft.text)
                        }) { Text(stringResource(Res.string.action_save)) }
                    }
                }

                else -> {
                    AsciiDocText(comment.body, model::openAttachment)
                }
            }
        }
    }
}

// --- History ---------------------------------------------------------------------------------

@Composable
private fun ActivitySection(model: TaskModel) {
    var open by remember { mutableStateOf(false) }
    val activity by model.activity.state.collectAsState()
    val rotation by animateFloatAsState(if (open) 0f else -90f, Motion.fast())
    SectionHeader(
        stringResource(Res.string.task_activity),
        Modifier.clickable {
            open = !open
        },
    ) { Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation)) }
    AnimatedVisibility(
        open,
        enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
        exit =
            shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = ReadableWidth)) {
            activity.valueOrNull.orEmpty().forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(activityText(entry, model), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(
                        formatRelative(entry.occurredAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun activityText(
    entry: ActivityDto,
    model: TaskModel,
): String {
    val actor = model.graph.users.name(entry.actorId)

    fun data(key: String) = (entry.data[key] as? JsonPrimitive)?.contentOrNull
    return when (entry.type) {
        ActivityTypes.TASK_CREATED -> {
            stringResource(Res.string.activity_task_created, actor)
        }

        ActivityTypes.TASK_STAGE_CHANGED -> {
            stringResource(
                Res.string.activity_stage_changed,
                actor,
                model.stages.firstOrNull { it.id.toString() == data("to") }?.name ?: "?",
            )
        }

        ActivityTypes.TASK_MOVED -> {
            stringResource(Res.string.activity_moved, actor)
        }

        ActivityTypes.TASK_ASSIGNEE_ADDED -> {
            stringResource(Res.string.activity_assignee_added, actor, model.graph.users.name(data("userId")?.let { Uuid.parseOrNull(it) }))
        }

        ActivityTypes.TASK_ASSIGNEE_REMOVED -> {
            stringResource(
                Res.string.activity_assignee_removed,
                actor,
                model.graph.users.name(data("userId")?.let { Uuid.parseOrNull(it) }),
            )
        }

        ActivityTypes.TASK_PROPERTY_CHANGED -> {
            stringResource(Res.string.activity_property_changed, actor)
        }

        else -> {
            stringResource(Res.string.activity_other, actor, entry.type)
        }
    }
}
