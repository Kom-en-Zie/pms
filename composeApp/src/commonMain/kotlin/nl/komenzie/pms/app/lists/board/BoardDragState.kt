package nl.komenzie.pms.app.lists.board

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.toSize
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.task.TaskDto
import kotlin.uuid.Uuid

/** Where a dragged card would land: a column (stage), at an index among its other cards. */
internal data class DropTarget(
    val stageId: Uuid,
    val index: Int,
)

/** A card being dragged. Positions are in root coordinates. */
@Stable
internal class DraggedCard(
    val task: TaskDto,
    val pointerId: PointerId,
    /** Where the card was grabbed, from its top left corner. */
    val grab: Offset,
    val size: Size,
    pointer: Offset,
    target: DropTarget,
) {
    var pointer by mutableStateOf(pointer)
    var target by mutableStateOf(target)
}

/**
 * Dragging cards across the board. Columns and cards report where they are on screen, so the card
 * under the pointer can be found; only those currently laid out (on screen) are known.
 */
@Stable
internal class BoardDragState {
    var dragged by mutableStateOf<DraggedCard?>(null)

    /** The board's own bounds, and those of every column and card on screen, in root coordinates. */
    var board = Rect.Zero
    val columns = mutableMapOf<Uuid, Rect>()
    val cards = mutableMapOf<Uuid, Rect>()

    /**
     * Where a card dropped at [pointer] would land, given each column's cards in order: the column
     * nearest to it sideways, before the first card whose middle is below it.
     */
    fun targetAt(
        pointer: Offset,
        columnCards: Map<Uuid, List<TaskDto>>,
        dragged: Uuid,
    ): DropTarget? {
        val column = columns.minByOrNull { (_, bounds) -> horizontalDistance(pointer.x, bounds) }?.key ?: return null
        val cards = columnCards[column].orEmpty().filter { it.id != dragged }
        val below = cards.indexOfFirst { card -> this.cards[card.id]?.let { it.center.y > pointer.y } == true }
        // Below every card on screen: after the last of them (more may follow off screen).
        return DropTarget(column, if (below >= 0) below else cards.indexOfLast { it.id in this.cards } + 1)
    }

    private fun horizontalDistance(
        x: Float,
        bounds: Rect,
    ) = when {
        x < bounds.left -> bounds.left - x
        x > bounds.right -> x - bounds.right
        else -> 0f
    }
}

/** Bounds in root coordinates, not clipped by a scrolling parent. */
internal fun LayoutCoordinates.boundsInRootUnclipped() = Rect(positionInRoot(), size.toSize())

/**
 * Where a card dropped at [target] goes among its siblings: right after the card above it, or before
 * the card below it at the top of a column. Null in an empty column: there the task keeps its place
 * among its siblings, which only changes the order elsewhere (another column, the list view).
 */
internal fun placementFor(
    target: DropTarget,
    columnCards: List<TaskDto>,
): Placement? {
    val above = columnCards.getOrNull(target.index - 1)
    val below = columnCards.getOrNull(target.index)
    return when {
        above != null -> Placement.After(above.id)
        below != null -> Placement.Before(below.id)
        else -> null
    }
}
