package nl.komenzie.pms.app.tasks.sections

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_links
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.TaskSection
import org.jetbrains.compose.resources.stringResource

/** Links from the task to the web. */
@Composable
internal fun LinksSection(
    canEdit: Boolean,
    model: TaskModel,
) {
    val links by model.relations.links.state
        .collectAsState()
    val linkList = links.valueOrNull.orEmpty()
    if (linkList.isEmpty() && !canEdit) return

    TaskSectionFrame(
        TaskSection.LINKS,
        stringResource(Res.string.task_links),
        empty = linkList.isEmpty(),
        model = model,
        summary = if (linkList.isNotEmpty()) "${linkList.size}" else null,
    ) {
        Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            linkList.forEach { link ->
                LinkRow(
                    link,
                    canEdit,
                    onOpen = { link.url?.let(model.graph.platform::openInNewTab) },
                    onRemove = { model.relations.deleteLink(link.id) },
                )
            }
            if (canEdit) AddLinkField(onAdd = model.relations::addLink)
        }
    }
}
