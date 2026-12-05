package nl.komenzie.pms.app.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.StageChip
import nl.komenzie.pms.app.components.TaskMeta
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.shared.task.MyTaskDto

/** One of someone's open tasks in their profile: title, where it is, when it is due and its stage. */
@Composable
internal fun ProfileTaskRow(
    item: MyTaskDto,
    onOpen: () -> Unit,
) {
    Row(
        Modifier
            .bleed(Space.S)
            .fillMaxWidth()
            .clip(PmsTheme.shapes.small)
            .clickable(onClick = onOpen)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.S, vertical = Space.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.task.title, style = PmsTheme.type.body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${item.spaceName} › ${item.listName}",
                style = PmsTheme.type.caption,
                color = PmsTheme.colors.contentSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            TaskMeta(item.task.copy(assigneeIds = emptyList()), emptyList())
        }
        Spacer(Modifier.width(Space.S))
        StageChip(item.stage)
    }
}

/** Lets the hover tint reach [amount] past both sides, so the text stays lined up with the rest. */
private fun Modifier.bleed(amount: Dp) =
    layout { measurable, constraints ->
        if (!constraints.hasBoundedWidth) {
            return@layout measurable
                .measure(
                    constraints,
                ).let { layout(it.width, it.height) { it.place(0, 0) } }
        }
        val extra = amount.roundToPx() * 2
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
            )
        layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
    }
