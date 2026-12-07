package nl.komenzie.pms.shared.api

import kotlin.uuid.Uuid

/** The new position of the moved item, plus siblings that had to be renumbered to make room. */
data class OrderingResult(
    val position: Double,
    val renumbered: Map<Uuid, Double> = emptyMap(),
)

/**
 * Positions of ordered siblings. Positions are doubles: an item placed between two others gets
 * the midpoint, so usually nothing else changes. When the gap gets too small, all siblings are
 * renumbered 1, 2, 3, ...
 */
object Ordering {
    private const val MIN_GAP = 1e-6

    /**
     * @param siblings the other items (not the one being placed) with their current positions
     */
    fun place(
        siblings: List<Pair<Uuid, Double>>,
        placement: Placement,
    ): OrderingResult {
        val sorted = siblings.sortedBy { it.second }
        val index =
            when (placement) {
                Placement.Start -> {
                    0
                }

                Placement.End -> {
                    sorted.size
                }

                is Placement.After -> {
                    indexOf(sorted, placement.id) + 1
                }

                is Placement.Before -> {
                    indexOf(sorted, placement.id)
                }
            }
        val before = sorted.getOrNull(index - 1)?.second
        val after = sorted.getOrNull(index)?.second
        val position =
            when {
                before == null && after == null -> 1.0
                before == null -> after!! - 1.0
                after == null -> before + 1.0
                else -> (before + after) / 2
            }
        val crowded = (before != null && position - before < MIN_GAP) || (after != null && after - position < MIN_GAP)
        if (!crowded) return OrderingResult(position)
        // Renumber everything with the new item at `index`.
        val renumbered = LinkedHashMap<Uuid, Double>()
        sorted.forEachIndexed { i, (id, _) -> renumbered[id] = (if (i < index) i + 1 else i + 2).toDouble() }
        return OrderingResult((index + 1).toDouble(), renumbered)
    }

    private fun indexOf(
        sorted: List<Pair<Uuid, Double>>,
        id: Uuid,
    ): Int {
        val i = sorted.indexOfFirst { it.first == id }
        require(i >= 0) { "Unknown sibling $id" }
        return i
    }
}
