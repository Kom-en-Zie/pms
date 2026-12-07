package nl.komenzie.pms.app.lists.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.QuickAdd
import nl.komenzie.pms.app.components.StageChip
import nl.komenzie.pms.app.designsystem.feedback.EmptyState
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.list_no_tasks_in_stage
import nl.komenzie.pms.app.resources.task_quick_add
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageDto
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** A dragged card's slot, while it would land in this column. */
internal class DropSlot(
    val taskId: Uuid,
    val index: Int,
    val height: Dp,
)

/** What a column lists: its cards, and the slot of a card dragged over it. */
private sealed interface Entry {
    /** The slot takes the dragged card's key, so within a column it slides instead of reappearing. */
    val key: Uuid

    class Card(
        val task: TaskDto,
    ) : Entry {
        override val key get() = task.id
    }

    class Slot(
        val slot: DropSlot,
    ) : Entry {
        override val key get() = slot.taskId
    }
}

/**
 * One stage on the board: its name and number of tasks, quick add in the first stage, and its cards
 * in order. While a card is dragged, [cards] leaves it out and [drop] shows where it would land.
 */
@Composable
internal fun BoardColumn(
    stage: StageDto,
    stages: List<StageDto>,
    count: Int,
    cards: List<TaskDto>,
    drop: DropSlot?,
    listState: LazyListState,
    drag: BoardDragState,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    showQuickAdd: Boolean,
    assignees: (TaskDto) -> List<String>,
    onQuickAdd: (String) -> Unit,
    onOpen: (TaskDto) -> Unit,
    onStage: (TaskDto, StageDto) -> Unit,
    onPickUp: (Uuid, PointerInputChange) -> Unit,
) {
    DisposableEffect(stage.id) { onDispose { drag.columns.remove(stage.id) } }
    Surface(
        Modifier
            .width(280.dp)
            .fillMaxHeight()
            .onGloballyPositioned { drag.columns[stage.id] = it.boundsInRootUnclipped() },
        color = PmsTheme.colors.backgroundSunken,
        shape = PmsTheme.shapes.large,
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                StageChip(stage)
                Spacer(Modifier.width(8.dp))
                Text(count.toString(), style = PmsTheme.type.bodySmall, color = PmsTheme.colors.contentSubtle)
            }
            if (showQuickAdd) {
                QuickAdd(stringResource(Res.string.task_quick_add).substringBefore(" ("), Modifier.padding(vertical = 4.dp), onQuickAdd)
            }
            val entries = cards.map<TaskDto, Entry> { Entry.Card(it) }.toMutableList()
            if (drop != null) entries.add(drop.index.coerceIn(0, entries.size), Entry.Slot(drop))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                if (entries.isEmpty()) item(key = "empty") { EmptyState(stringResource(Res.string.list_no_tasks_in_stage)) }
                items(entries, key = { it.key.toString() }) { entry ->
                    val placement = Modifier.animateItem(Motion.fast(), Motion.placement, Motion.fast())
                    when (entry) {
                        is Entry.Slot -> {
                            DropPlaceholder(entry.slot.height, placement)
                        }

                        is Entry.Card -> {
                            val task = entry.task
                            DisposableEffect(task.id) { onDispose { drag.cards.remove(task.id) } }
                            BoardCard(
                                task = task,
                                stage = stage,
                                stages = stages,
                                assignees = assignees(task),
                                selected = task.id == selected,
                                enabled = task.id !in pending,
                                canEdit = canEdit,
                                onClick = { onOpen(task) },
                                onStage = { onStage(task, it) },
                                modifier =
                                    placement
                                        .fillMaxWidth()
                                        .onGloballyPositioned { drag.cards[task.id] = it.boundsInRootUnclipped() }
                                        .dragToMove(task.id, canEdit && task.id !in pending) { onPickUp(task.id, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
