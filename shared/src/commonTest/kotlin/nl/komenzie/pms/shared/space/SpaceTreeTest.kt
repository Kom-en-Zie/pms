package nl.komenzie.pms.shared.space

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class SpaceTreeTest {
    private val global = Uuid.random()
    private val media = Uuid.random()
    private val streaming = Uuid.random()
    private val audio = Uuid.random()

    private val tree =
        SpaceTree(
            listOf(
                SpaceNode(global, null),
                SpaceNode(media, global),
                SpaceNode(streaming, media),
                SpaceNode(audio, global),
            ),
        )

    @Test
    fun `path runs from the root down to the space`() {
        assertEquals(listOf(global, media, streaming), tree.pathFromRoot(streaming))
        assertEquals(listOf(global), tree.pathFromRoot(global))
    }

    @Test
    fun `subtree lists parents before children`() {
        assertEquals(listOf(media, streaming), tree.subtree(media))
        assertEquals(global, tree.topDown().first())
        assertEquals(4, tree.topDown().size)
    }

    @Test
    fun `a space cannot move below itself or its descendants`() {
        assertFalse(tree.canMove(media, media))
        assertFalse(tree.canMove(media, streaming))
        assertFalse(tree.canMove(global, media))
        assertTrue(tree.canMove(streaming, audio))
        assertTrue(tree.canMove(audio, streaming))
    }

    @Test
    fun `a tree needs exactly one root`() {
        assertFailsWith<IllegalArgumentException> {
            SpaceTree(listOf(SpaceNode(global, null), SpaceNode(media, null)))
        }
    }

    @Test
    fun `cycles are rejected`() {
        val a = Uuid.random()
        val b = Uuid.random()
        assertFailsWith<IllegalArgumentException> {
            SpaceTree(listOf(SpaceNode(global, null), SpaceNode(a, b), SpaceNode(b, a)))
        }
    }
}
