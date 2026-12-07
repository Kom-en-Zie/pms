package nl.komenzie.pms.app.lists.board

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.lists.TaskListModel
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import kotlin.uuid.Uuid

/** Near an edge, a dragged card scrolls the board (sideways) or its column; faster closer to it. */
private val ScrollEdge = 56.dp
private val MaxScrollPerFrame = 16.dp

/**
 * A list's tasks as cards in a column per stage. Cards can be dragged to another column and to
 * another place within one: they keep that place, as they have one position among their siblings
 * for every view of the list.
 */
@Composable
internal fun Board(
    tasks: List<TaskDto>,
    stages: List<StageDto>,
    selected: Uuid?,
    pending: Set<Uuid>,
    canEdit: Boolean,
    model: TaskListModel,
    open: (TaskDto) -> Unit,
) {
    val users by model.graph.users.users
        .collectAsState()
    val byStage =
        remember(tasks) {
            tasks.groupBy { it.stageId }.mapValues { (_, column) ->
                column.sortedWith(compareBy({ it.position }, { it.number }))
            }
        }
    val columns by rememberUpdatedState(byStage)
    val drag = remember { BoardDragState() }
    val rowState = rememberLazyListState()
    val columnStates = remember { mutableMapOf<Uuid, LazyListState>() }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val assignees = { task: TaskDto -> task.assigneeIds.mapNotNull { users[it]?.displayName } }

    fun pickUp(
        taskId: Uuid,
        change: PointerInputChange,
    ) {
        val task = columns.values.flatten().firstOrNull { it.id == taskId } ?: return
        val bounds = drag.cards[taskId] ?: return
        val index = columns[task.stageId].orEmpty().indexOfFirst { it.id == taskId }
        drag.dragged =
            DraggedCard(task, change.id, change.position, bounds.size, bounds.topLeft + change.position, DropTarget(task.stageId, index))
        if (change.type != PointerType.Mouse) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** Moves the card to [pointer], and finds where it would land there. */
    fun follow(
        card: DraggedCard,
        pointer: Offset,
    ) {
        card.pointer = pointer
        drag.targetAt(pointer, columns, card.task.id)?.let { card.target = it }
    }

    fun drop(card: DraggedCard) {
        drag.dragged = null
        val task = columns.values.flatten().firstOrNull { it.id == card.task.id } ?: return
        val target = card.target
        // Dropped where it was picked up: nothing changes.
        if (target.stageId == task.stageId && target.index == columns[task.stageId].orEmpty().indexOfFirst { it.id == task.id }) return
        val stage = model.stage(target.stageId) ?: return
        model.move(task, stage, placementFor(target, columns[target.stageId].orEmpty().filter { it.id != task.id }))
    }

    val dragged = drag.dragged
    // Follows the card around: scrolls near the edges, and finds where it would land.
    LaunchedEffect(dragged) {
        val card = dragged ?: return@LaunchedEffect
        val edge = with(density) { ScrollEdge.toPx() }
        val maxStep = with(density) { MaxScrollPerFrame.toPx() }

        fun step(
            position: Float,
            start: Float,
            end: Float,
        ) = when {
            position < start + edge -> -maxStep * ((start + edge - position) / edge).coerceAtMost(1f)
            position > end - edge -> maxStep * ((position - end + edge) / edge).coerceAtMost(1f)
            else -> 0f
        }
        while (drag.dragged === card) {
            withFrameNanos { }
            val pointer = card.pointer
            val sideways = step(pointer.x, drag.board.left, drag.board.right)
            if (sideways != 0f) rowState.scrollBy(sideways)
            // Scrolling moves the cards under the pointer.
            follow(card, pointer)
            val column = drag.columns[card.target.stageId] ?: continue
            val down = step(pointer.y, column.top, column.bottom)
            if (down != 0f) columnStates[card.target.stageId]?.scrollBy(down)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { drag.board = it.boundsInRootUnclipped() }
            // Once picked up, the board follows the pointer: the card itself leaves its place.
            .pointerInput(drag) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val card = drag.dragged ?: continue
                        val change = event.changes.firstOrNull { it.id == card.pointerId } ?: continue
                        change.consume()
                        // Also on release: a quick drag can end before a frame found where it lands.
                        follow(card, drag.board.topLeft + change.position)
                        if (!change.pressed) drop(card)
                    }
                }
            },
    ) {
        LazyRow(
            Modifier.fillMaxSize(),
            state = rowState,
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(stages, key = { it.id.toString() }) { stage ->
                val all = byStage[stage.id].orEmpty()
                val target = dragged?.target?.takeIf { it.stageId == stage.id }
                BoardColumn(
                    stage = stage,
                    stages = stages,
                    count = all.size,
                    cards = if (dragged == null) all else all.filter { it.id != dragged.task.id },
                    drop = target?.let { DropSlot(dragged.task.id, it.index, with(density) { dragged.size.height.toDp() }) },
                    listState = columnStates.getOrPut(stage.id) { LazyListState() },
                    drag = drag,
                    selected = selected,
                    pending = pending,
                    canEdit = canEdit,
                    showQuickAdd =
                        canEdit && stage.category == StageCategory.NOT_STARTED && stage.id ==
                            model.workflow.value
                                ?.initialStage
                                ?.id,
                    assignees = assignees,
                    onQuickAdd = { model.quickAdd(it) },
                    onOpen = open,
                    onStage = model::setStage,
                    onPickUp = ::pickUp,
                )
            }
        }
        dragged?.let { card ->
            // The card under the pointer, slightly tilted, in the stage it would land in.
            val shape = PmsTheme.shapes.large
            BoardCard(
                task = card.task,
                stage = model.stage(card.target.stageId) ?: return@let,
                stages = stages,
                assignees = assignees(card.task),
                selected = false,
                enabled = true,
                canEdit = false,
                onClick = null,
                onStage = {},
                modifier =
                    Modifier
                        .offset { (card.pointer - card.grab - drag.board.topLeft).round() }
                        .size(with(density) { card.size.toDpSize() })
                        .graphicsLayer {
                            rotationZ = 2f
                            shadowElevation = 12.dp.toPx()
                            this.shape = shape
                        },
            )
        }
    }
}
