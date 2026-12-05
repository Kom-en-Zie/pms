package nl.komenzie.pms.app.tasks.properties

import androidx.compose.runtime.Composable
import nl.komenzie.pms.app.designsystem.date.DateChip
import nl.komenzie.pms.app.designsystem.input.Checkbox
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.property_empty
import nl.komenzie.pms.app.richtext.EditableRichText
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.PropertyValue
import org.jetbrains.compose.resources.stringResource

/** Edits one property value of a task, with the editor that fits the property's type. */
@Composable
internal fun PropertyEditor(
    property: EffectiveProperty,
    value: PropertyValue?,
    canEdit: Boolean,
    model: TaskModel,
) {
    val definition = property.definition

    fun set(newValue: PropertyValue?) = model.setProperty(definition.id, newValue)
    when (definition.type) {
        PropertyType.TEXT, PropertyType.URL, PropertyType.EMAIL, PropertyType.PHONE, PropertyType.NUMBER -> {
            TextPropertyEditor(definition.type, value, canEdit, ::set)
        }

        PropertyType.RICH_TEXT -> {
            EditableRichText(
                text = (value as? PropertyValue.RichText)?.asciidoc.orEmpty(),
                placeholder = stringResource(Res.string.property_empty),
                canEdit = canEdit,
                onSave = { set(if (it.isBlank()) null else PropertyValue.RichText(it)) },
                onOpenAttachment = model.files::open,
                uploadForText = model.files::uploadForText,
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
            DateTimePropertyEditor((value as? PropertyValue.DateTime)?.dateTime, canEdit) { set(it?.let(PropertyValue::DateTime)) }
        }

        PropertyType.SELECT -> {
            SelectPropertyEditor(
                definition.options,
                (value as? PropertyValue.Select)?.optionId,
                canEdit,
            ) { set(it?.let(PropertyValue::Select)) }
        }

        PropertyType.MULTI_SELECT -> {
            MultiSelectPropertyEditor(definition.options, (value as? PropertyValue.MultiSelect)?.optionIds.orEmpty(), canEdit) {
                set(if (it.isEmpty()) null else PropertyValue.MultiSelect(it))
            }
        }

        PropertyType.USERS -> {
            UsersPropertyEditor((value as? PropertyValue.Users)?.userIds.orEmpty(), canEdit, model.graph.users) {
                set(if (it.isEmpty()) null else PropertyValue.Users(it))
            }
        }

        PropertyType.ATTACHMENTS -> {
            AttachmentsPropertyEditor(
                ids = (value as? PropertyValue.Attachments)?.attachmentIds.orEmpty(),
                canEdit = canEdit,
                files = model.files,
                onChange = { set(if (it.isEmpty()) null else PropertyValue.Attachments(it)) },
                onUpload = { current -> model.files.uploadToProperty(definition.id, current) },
            )
        }
    }
}
