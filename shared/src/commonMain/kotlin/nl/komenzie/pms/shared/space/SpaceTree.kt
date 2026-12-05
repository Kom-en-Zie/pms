package nl.komenzie.pms.shared.space

import kotlin.uuid.Uuid

/** The minimum a [SpaceTree] needs to know about a space. */
data class SpaceNode(
    val id: Uuid,
    val parentId: Uuid?,
)

/**
 * The space hierarchy: one GLOBAL root, every other space has exactly one parent.
 *
 * Pure and framework-free, so the backend (permission checks, settings) and the clients (tree
 * navigation, showing what is inherited from where) use the same rules.
 */
class SpaceTree(
    nodes: Collection<SpaceNode>,
) {
    private val byId: Map<Uuid, SpaceNode> = nodes.associateBy { it.id }
    private val childrenById: Map<Uuid?, List<SpaceNode>> = nodes.groupBy { it.parentId }

    val root: SpaceNode =
        nodes.singleOrNull { it.parentId == null }
            ?: throw IllegalArgumentException("A space tree needs exactly one root (the GLOBAL space)")

    init {
        for (node in nodes) {
            require(node.parentId == null || node.parentId in byId) {
                "Space ${node.id} has unknown parent ${node.parentId}"
            }
        }
        // Every space must be reachable from the root exactly once (no cycles, no islands).
        val reachable = HashSet<Uuid>()
        val stack = ArrayDeque(listOf(root.id))
        while (stack.isNotEmpty()) {
            val id = stack.removeLast()
            check(reachable.add(id)) { "Space $id appears twice in the tree" }
            childrenById[id]?.forEach { stack.addLast(it.id) }
        }
        require(reachable.size == byId.size) { "The space tree contains a cycle" }
    }

    operator fun contains(id: Uuid): Boolean = id in byId

    fun children(id: Uuid): List<SpaceNode> = childrenById[id].orEmpty()

    fun parentOf(id: Uuid): Uuid? = (byId[id] ?: throw NoSuchElementException("Unknown space $id")).parentId

    /** The path from the root down to [id], both included. */
    fun pathFromRoot(id: Uuid): List<Uuid> {
        val path = ArrayList<Uuid>()
        var current: SpaceNode? = byId[id] ?: throw NoSuchElementException("Unknown space $id")
        while (current != null) {
            path += current.id
            current = current.parentId?.let { byId.getValue(it) }
        }
        return path.asReversed()
    }

    /** True if [ancestorId] is [id] itself or lies on its path to the root. */
    fun isSelfOrAncestor(
        ancestorId: Uuid,
        id: Uuid,
    ): Boolean = ancestorId in pathFromRoot(id)

    /** [id] and every space below it, parents before children. */
    fun subtree(id: Uuid): List<Uuid> {
        require(id in byId) { "Unknown space $id" }
        val result = ArrayList<Uuid>()
        val queue = ArrayDeque(listOf(id))
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            result += current
            children(current).forEach { queue.addLast(it.id) }
        }
        return result
    }

    /** Every space, parents before children. */
    fun topDown(): List<Uuid> = subtree(root.id)

    /**
     * Whether [spaceId] may be moved below [newParentId]: the root never moves, and a space can't
     * be moved below itself or one of its descendants.
     */
    fun canMove(
        spaceId: Uuid,
        newParentId: Uuid,
    ): Boolean = spaceId != root.id && newParentId in byId && !isSelfOrAncestor(spaceId, newParentId)
}
