package nl.komenzie.pms.app.tasks

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.AttachmentImage
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.ConfirmDialog
import nl.komenzie.pms.app.designsystem.DateChip
import nl.komenzie.pms.app.designsystem.Motion
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.formatSize
import nl.komenzie.pms.app.designsystem.onEnter
import nl.komenzie.pms.app.designsystem.parseHexColor
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_delete
import nl.komenzie.pms.app.resources.action_open
import nl.komenzie.pms.app.resources.attachment_delete_permanently
import nl.komenzie.pms.app.resources.attachment_delete_permanently_confirm
import nl.komenzie.pms.app.resources.attachment_delete_permanently_title
import nl.komenzie.pms.app.resources.attachment_missing
import nl.komenzie.pms.app.resources.property_add_file
import nl.komenzie.pms.app.resources.property_choose
import nl.komenzie.pms.app.resources.property_empty
import nl.komenzie.pms.app.resources.relation_BLOCKS
import nl.komenzie.pms.app.resources.relation_DUPLICATES
import nl.komenzie.pms.app.resources.relation_RELATES_TO
import nl.komenzie.pms.app.resources.task_attachments
import nl.komenzie.pms.app.resources.task_attachments_empty
import nl.komenzie.pms.app.resources.task_link_add
import nl.komenzie.pms.app.resources.task_links
import nl.komenzie.pms.app.resources.task_properties
import nl.komenzie.pms.app.resources.task_relation_add
import nl.komenzie.pms.app.resources.task_relations
import nl.komenzie.pms.app.resources.task_upload
import nl.komenzie.pms.app.resources.usage_COMMENT
import nl.komenzie.pms.app.resources.usage_DESCRIPTION
import nl.komenzie.pms.app.resources.usage_PROPERTY
import nl.komenzie.pms.app.resources.usage_UPLOAD
import nl.komenzie.pms.shared.attachment.AttachmentSource
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationType
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

// --- Properties ------------------------------------------------------------------------------

@Composable
internal fun PropertiesSection(
    task: TaskDto,
    canEdit: Boolean,
    model: TaskModel,
) {
    val properties by model.properties.state.collectAsState()
    val shown = properties.valueOrNull.orEmpty()
    if (shown.isEmpty()) return
    SectionHeader(stringResource(Res.string.task_properties))
    Column(Modifier.widthIn(max = ReadableWidth), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        shown.forEach { property ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    property.definition.name + if (property.required) " *" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(140.dp).padding(end = 12.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.weight(1f)) { PropertyEditor(property, task.properties[property.definition.id], canEdit, model) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PropertyEditor(
    property: EffectiveProperty,
    value: PropertyValue?,
    canEdit: Boolean,
    model: TaskModel,
) {
    val definition = property.definition
    val id = definition.id

    fun set(newValue: PropertyValue?) = model.setProperty(id, newValue)
    when (definition.type) {
        PropertyType.TEXT, PropertyType.URL, PropertyType.EMAIL, PropertyType.PHONE, PropertyType.NUMBER -> {
            val current =
                when (value) {
                    is PropertyValue.Text -> value.text
                    is PropertyValue.Url -> value.url
                    is PropertyValue.Email -> value.email
                    is PropertyValue.Phone -> value.phone
                    is PropertyValue.Number -> value.number.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
                    else -> ""
                }
            InlineTextValue(current, canEdit) { text ->
                set(
                    if (text.isBlank()) {
                        null
                    } else {
                        when (definition.type) {
                            PropertyType.URL -> {
                                PropertyValue.Url(if (text.startsWith("http")) text else "https://$text")
                            }

                            PropertyType.EMAIL -> {
                                PropertyValue.Email(text)
                            }

                            PropertyType.PHONE -> {
                                PropertyValue.Phone(text)
                            }

                            PropertyType.NUMBER -> {
                                text.replace(',', '.').toDoubleOrNull()?.let { PropertyValue.Number(it) }
                                    ?: return@InlineTextValue
                            }

                            else -> {
                                PropertyValue.Text(text)
                            }
                        }
                    },
                )
            }
        }

        PropertyType.RICH_TEXT -> {
            EditableRichText(
                text = (value as? PropertyValue.RichText)?.asciidoc.orEmpty(),
                placeholder = stringResource(Res.string.property_empty),
                canEdit = canEdit,
                onSave = { set(if (it.isBlank()) null else PropertyValue.RichText(it)) },
                onOpenAttachment = model::openAttachment,
                uploadForText = model::uploadForText,
            )
        }

        PropertyType.CHECKBOX -> {
            Checkbox(
                (value as? PropertyValue.Checkbox)?.checked == true,
                onCheckedChange = { set(PropertyValue.Checkbox(it)) },
                enabled = canEdit,
            )
        }

        PropertyType.DATE -> {
            DateChip((value as? PropertyValue.Date)?.date, stringResource(Res.string.property_empty), {
                set(it?.let(PropertyValue::Date))
            }, enabled = canEdit)
        }

        PropertyType.DATE_TIME -> {
            val dateTime = (value as? PropertyValue.DateTime)?.dateTime
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateChip(dateTime?.date, stringResource(Res.string.property_empty), { date ->
                    set(date?.let { PropertyValue.DateTime(LocalDateTime(it, dateTime?.time ?: LocalTime(0, 0))) })
                }, enabled = canEdit)
                if (dateTime != null) {
                    InlineTextValue(dateTime.time.toString().take(5), canEdit, Modifier.width(96.dp)) { text ->
                        runCatching { LocalTime.parse(if (text.length == 4) "0$text" else text) }.getOrNull()?.let { time ->
                            set(PropertyValue.DateTime(LocalDateTime(dateTime.date, time)))
                        }
                    }
                }
            }
        }

        PropertyType.SELECT -> {
            var open by remember { mutableStateOf(false) }
            val selected = definition.options.firstOrNull { it.id == (value as? PropertyValue.Select)?.optionId }
            Box {
                AssistChip(
                    onClick = { open = true },
                    enabled = canEdit,
                    leadingIcon =
                        selected?.color?.let { color ->
                            { Box(Modifier.size(10.dp).clip(CircleShape).background(parseHexColor(color)!!)) }
                        },
                    label = { Text(selected?.label ?: stringResource(Res.string.property_choose)) },
                )
                DropdownMenu(open, onDismissRequest = { open = false }) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.property_empty)) }, onClick = {
                        open = false
                        set(null)
                    })
                    definition.options.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label) }, onClick = {
                            open = false
                            set(PropertyValue.Select(option.id))
                        })
                    }
                }
            }
        }

        PropertyType.MULTI_SELECT -> {
            val selected = (value as? PropertyValue.MultiSelect)?.optionIds.orEmpty()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                definition.options.forEach { option ->
                    FilterChip(
                        selected = option.id in selected,
                        onClick = {
                            val next = if (option.id in selected) selected - option.id else selected + option.id
                            set(if (next.isEmpty()) null else PropertyValue.MultiSelect(next))
                        },
                        enabled = canEdit,
                        label = { Text(option.label) },
                    )
                }
            }
        }

        PropertyType.USERS -> {
            val selected = (value as? PropertyValue.Users)?.userIds.orEmpty()
            val users by model.graph.users.users
                .collectAsState()
            var open by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                selected.forEach { userId ->
                    InputChip(
                        selected = false,
                        onClick = { if (canEdit) set((selected - userId).takeIf { it.isNotEmpty() }?.let(PropertyValue::Users)) },
                        avatar = { Avatar(model.graph.users.name(userId), 20.dp) },
                        label = { Text(model.graph.users.name(userId)) },
                        trailingIcon = if (canEdit) ({ Icon(PmsIcons.Close, null, Modifier.size(16.dp)) }) else null,
                    )
                }
                if (canEdit) {
                    Box {
                        IconButton(onClick = { open = true }) { Icon(PmsIcons.Add, null) }
                        DropdownMenu(open, onDismissRequest = { open = false }) {
                            users.values.filter { it.id !in selected }.sortedBy { it.displayName.lowercase() }.forEach { user ->
                                DropdownMenuItem(text = {
                                    Text(
                                        user.displayName,
                                    )
                                }, leadingIcon = { Avatar(user.displayName, 24.dp) }, onClick = {
                                    open = false
                                    set(PropertyValue.Users(selected + user.id))
                                })
                            }
                        }
                    }
                }
            }
        }

        PropertyType.ATTACHMENTS -> {
            val ids = (value as? PropertyValue.Attachments)?.attachmentIds.orEmpty()
            val files by model.attachments.state.collectAsState()
            val known = files.valueOrNull.orEmpty().associateBy { it.attachment.id }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ids.forEach { fileId ->
                    InputChip(
                        selected = false,
                        onClick = { model.openAttachment(fileId) },
                        avatar = { Icon(PmsIcons.File, null, Modifier.size(18.dp)) },
                        label = {
                            Text(
                                known[fileId]?.attachment?.fileName ?: stringResource(Res.string.attachment_missing),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingIcon =
                            if (canEdit) {
                                {
                                    Icon(
                                        PmsIcons.Close,
                                        null,
                                        Modifier.size(16.dp).clickable {
                                            set((ids - fileId).takeIf { it.isNotEmpty() }?.let(PropertyValue::Attachments))
                                        },
                                    )
                                }
                            } else {
                                null
                            },
                    )
                }
                if (canEdit) {
                    TextButton(
                        onClick = { model.uploadToProperty(id, ids) },
                    ) { Text(stringResource(Res.string.property_add_file)) }
                }
            }
        }
    }
}

/** A value shown as text and edited in place; saves on Enter or when leaving the field. */
@Composable
private fun InlineTextValue(
    value: String,
    canEdit: Boolean,
    modifier: Modifier = Modifier,
    onSave: (String) -> Unit,
) {
    var text by remember(value) { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.replace("\n", "") },
        enabled = canEdit,
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.property_empty)) },
        textStyle = MaterialTheme.typography.bodyMedium,
        modifier =
            modifier
                .fillMaxWidth()
                .onFocusChanged {
                    if (focused && !it.isFocused && text != value) onSave(text.trim())
                    focused = it.isFocused
                }.onEnter { if (text != value) onSave(text.trim()) },
    )
}

// --- Attachments -----------------------------------------------------------------------------

@Composable
internal fun AttachmentsSection(
    canEdit: Boolean,
    isManager: Boolean,
    model: TaskModel,
) {
    val files by model.attachments.state.collectAsState()
    val all = files.valueOrNull.orEmpty()
    var purging by remember { mutableStateOf<TaskAttachmentDto?>(null) }
    SectionHeader(stringResource(Res.string.task_attachments)) {
        if (canEdit) {
            TextButton(onClick = model::upload) {
                Icon(PmsIcons.Attach, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.task_upload))
            }
        }
    }
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (model.uploading.intValue > 0) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (all.isEmpty()) {
            Text(
                stringResource(Res.string.task_attachments_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        all.forEach { entry ->
            val file = entry.attachment
            var menu by remember { mutableStateOf(false) }
            val mayDelete = canEdit && (file.uploadedBy == model.graph.me.user.id || isManager)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        model.openAttachment(file.id)
                    }.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (file.contentType.startsWith("image/")) {
                    AttachmentImage(file.id, file.fileName, Modifier.size(48.dp), maxHeight = 48.dp, crop = true)
                } else {
                    Box(
                        Modifier.size(48.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(PmsIcons.File, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(file.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        formatSize(file.sizeBytes) + " · " +
                            entry.usages
                                .map { it.source }
                                .distinct()
                                .map { usageLabel(it) }
                                .joinToString(", "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(PmsIcons.More, null) }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = {
                            Text(
                                stringResource(Res.string.action_open),
                            )
                        }, leadingIcon = { Icon(PmsIcons.OpenInNew, null) }, onClick = {
                            menu = false
                            model.openAttachment(file.id)
                        })
                        if (mayDelete) {
                            DropdownMenuItem(text = {
                                Text(
                                    stringResource(Res.string.action_delete),
                                )
                            }, leadingIcon = { Icon(PmsIcons.Delete, null) }, onClick = {
                                menu = false
                                model.deleteAttachment(file.id)
                            })
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(Res.string.attachment_delete_permanently),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = { Icon(PmsIcons.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menu = false
                                    purging = entry
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    purging?.let { entry ->
        ConfirmDialog(
            stringResource(Res.string.attachment_delete_permanently_title),
            entry.attachment.fileName + "\n\n" + stringResource(Res.string.attachment_delete_permanently_confirm),
            stringResource(Res.string.attachment_delete_permanently),
            onConfirm = { model.deletePermanently(entry.attachment.id) },
            onDismiss = { purging = null },
        )
    }
}

@Composable
private fun usageLabel(source: AttachmentSource): String =
    stringResource(
        when (source) {
            AttachmentSource.UPLOAD -> Res.string.usage_UPLOAD
            AttachmentSource.DESCRIPTION -> Res.string.usage_DESCRIPTION
            AttachmentSource.COMMENT -> Res.string.usage_COMMENT
            AttachmentSource.PROPERTY -> Res.string.usage_PROPERTY
        },
    )

// --- Relations and links ---------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RelationsSection(
    canEdit: Boolean,
    model: TaskModel,
) {
    val relations by model.relations.state.collectAsState()
    val related by model.related.state.collectAsState()
    val links by model.links.state.collectAsState()
    val relationList = relations.valueOrNull.orEmpty()
    val linkList = links.valueOrNull.orEmpty()
    var number by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TaskRelationType.RELATES_TO) }
    var typeMenu by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    if (relationList.isEmpty() && linkList.isEmpty() && !canEdit) return

    SectionHeader(stringResource(Res.string.task_relations))
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            relationList.forEach { relation ->
                val other = if (relation.fromTaskId == model.id) relation.toTaskId else relation.fromTaskId
                InputChip(
                    selected = false,
                    onClick = { model.openTask(other) },
                    label = {
                        val task = related.valueOrNull?.get(other)
                        Text(
                            relationLabel(relation.type) + " " + (
                                task?.let {
                                    "#${it.number} ${it.title}"
                                } ?: "…"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon =
                        if (canEdit) {
                            (
                                {
                                    Icon(PmsIcons.Close, null, Modifier.size(16.dp).clickable { model.deleteRelation(relation.id) })
                                }
                            )
                        } else {
                            null
                        },
                )
            }
        }
        if (canEdit) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    TextButton(onClick = { typeMenu = true }) { Text(relationLabel(type)) }
                    DropdownMenu(typeMenu, onDismissRequest = { typeMenu = false }) {
                        TaskRelationType.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(relationLabel(option)) }, onClick = {
                                type = option
                                typeMenu = false
                            })
                        }
                    }
                }
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.filter(Char::isDigit) },
                    singleLine = true,
                    placeholder = { Text(stringResource(Res.string.task_relation_add)) },
                    prefix = { Text("#") },
                    modifier =
                        Modifier.weight(1f).onEnter {
                            number.toLongOrNull()?.let { model.addRelation(it, type) }
                            number = ""
                        },
                )
            }
        }
        SectionHeader(stringResource(Res.string.task_links))
        linkList.forEach { link ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(PmsIcons.Link, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    link.title ?: link.url ?: link.externalId ?: "",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f).clickable { link.url?.let(model.graph.platform::openInNewTab) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (canEdit) IconButton(onClick = { model.deleteLink(link.id) }) { Icon(PmsIcons.Close, null) }
            }
        }
        if (canEdit) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it.trim() },
                singleLine = true,
                leadingIcon = { Icon(PmsIcons.Link, null) },
                placeholder = { Text(stringResource(Res.string.task_link_add)) },
                modifier =
                    Modifier.fillMaxWidth().onEnter {
                        if (url.isNotBlank()) {
                            model.addLink(if (url.startsWith("http")) url else "https://$url")
                            url = ""
                        }
                    },
            )
        }
    }
}

@Composable
private fun relationLabel(type: TaskRelationType): String =
    stringResource(
        when (type) {
            TaskRelationType.BLOCKS -> Res.string.relation_BLOCKS
            TaskRelationType.RELATES_TO -> Res.string.relation_RELATES_TO
            TaskRelationType.DUPLICATES -> Res.string.relation_DUPLICATES
        },
    )
