package nl.komenzie.pms.app.spaces.home

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.button.TextButton
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.home_show_all
import nl.komenzie.pms.app.spaces.ListRow
import nl.komenzie.pms.shared.list.TaskListDto
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The first [max] of [lists] under a header with "Alles bekijken"; nothing when there are none. */
internal fun LazyListScope.listPreview(
    key: String,
    title: StringResource,
    lists: List<TaskListDto>,
    max: Int,
    location: (TaskListDto) -> String?,
    onShowAll: () -> Unit,
    onOpen: (TaskListDto) -> Unit,
) {
    if (lists.isEmpty()) return
    item(key = "h-$key") {
        SectionHeader(stringResource(title)) {
            TextButton(onClick = onShowAll) { Text(stringResource(Res.string.home_show_all)) }
        }
    }
    items(lists.take(max), key = { "$key-${it.id}" }) { list ->
        ListRow(list, location(list), Modifier.animateItem()) { onOpen(list) }
    }
}
