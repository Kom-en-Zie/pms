package nl.komenzie.pms.app.tasks.sections

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_links
import nl.komenzie.pms.app.resources.task_relations
import nl.komenzie.pms.app.tasks.TaskModel
import org.jetbrains.compose.resources.stringResource

/** The tasks this one is connected to, and links to the web. */
@Composable
internal fun RelationsSection(
    canEdit: Boolean,
    model: TaskModel,
) {
    val relations by model.relations.items.state
        .collectAsState()
    val related by model.relations.related.state
        .collectAsState()
    val links by model.relations.links.state
        .collectAsState()
    val relationList = relations.valueOrNull.orEmpty()
    val linkList = links.valueOrNull.orEmpty()
    if (relationList.isEmpty() && linkList.isEmpty() && !canEdit) return

    SectionHeader(stringResource(Res.string.task_relations))
    Column(Modifier.widthIn(max = ReadableWidth).animateContentSize(Motion.fast()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RelationChips(
            relations = relationList,
            related = related.valueOrNull.orEmpty(),
            taskId = model.id,
            canEdit = canEdit,
            onOpen = model::openTask,
            onRemove = model.relations::delete,
        )
        if (canEdit) AddRelationField(onAdd = model.relations::add)
        SectionHeader(stringResource(Res.string.task_links))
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
