package nl.komenzie.pms.app.tasks.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import nl.komenzie.pms.app.designsystem.layout.CollapsibleSection
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection

/** A collapsible section of the task, open or closed as [TaskModel.sections] says. */
@Composable
internal fun TaskSectionFrame(
    section: TaskSection,
    title: String,
    empty: Boolean,
    model: TaskModel,
    summary: String? = null,
    trailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val sections = model.sections
    LaunchedEffect(empty) { if (!empty) sections.contentShown(section) }
    CollapsibleSection(
        title = title,
        expanded = sections.isExpanded(section, empty),
        onToggle = { sections.toggle(section, empty) },
        summary = summary,
        trailing = trailing,
        content = content,
    )
}
