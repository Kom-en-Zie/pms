package nl.komenzie.pms.app.spaces

import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import kotlin.uuid.Uuid

/** The visible spaces as a tree under the global space (a space whose parent is hidden hangs under it). */
class SpaceIndex(
    spaces: List<SpaceDto>,
) {
    private val byId = spaces.associateBy { it.id }
    private val visible = spaces.filter { it.kind == SpaceKind.SPACE && it.archivedAt == null }
    private val children =
        visible
            .groupBy { space -> space.parentId?.takeIf { parent -> visible.any { it.id == parent } } ?: WellKnownIds.GLOBAL_SPACE }
            .mapValues { (_, list) -> list.sortedWith(compareBy({ it.position }, { it.name.lowercase() })) }

    fun childrenOf(id: Uuid): List<SpaceDto> = children[id].orEmpty()

    /** [root] and everything under it, in tree order; every space for the global space. */
    fun subtree(root: Uuid): List<SpaceDto> {
        fun walk(id: Uuid): List<SpaceDto> = childrenOf(id).flatMap { listOf(it) + walk(it.id) }
        return listOfNotNull(visible.firstOrNull { it.id == root }) + walk(root)
    }

    /** "Media › Streaming": where a space sits under Kom en Zie. */
    fun path(id: Uuid): String =
        generateSequence(byId[id]) { space -> space.parentId?.let { byId[it] } }
            .filter { it.kind == SpaceKind.SPACE }
            .toList()
            .reversed()
            .joinToString(" › ") { it.name }
}
