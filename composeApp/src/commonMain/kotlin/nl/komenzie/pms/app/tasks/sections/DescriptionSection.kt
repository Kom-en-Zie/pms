package nl.komenzie.pms.app.tasks.sections

import androidx.compose.runtime.Composable
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_description
import nl.komenzie.pms.app.resources.task_description_empty
import nl.komenzie.pms.app.richtext.EditableRichText
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DescriptionSection(
    description: String,
    canEdit: Boolean,
    model: TaskModel,
) {
    TaskSectionFrame(TaskSection.DESCRIPTION, stringResource(Res.string.task_description), description.isBlank(), model) {
        EditableRichText(
            text = description,
            placeholder = stringResource(Res.string.task_description_empty),
            canEdit = canEdit,
            onSave = model::setDescription,
            onOpenAttachment = model.files::open,
            uploadForText = model.files::uploadForText,
        )
    }
}
