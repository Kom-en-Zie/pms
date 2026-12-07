package nl.komenzie.pms.shared.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class OrderingTest {
    private val a = Uuid.random()
    private val b = Uuid.random()
    private val siblings = listOf(a to 1.0, b to 2.0)

    @Test
    fun `places at the start, the end or after a sibling`() {
        assertEquals(0.0, Ordering.place(siblings, Placement.Start).position)
        assertEquals(3.0, Ordering.place(siblings, Placement.End).position)
        assertEquals(1.5, Ordering.place(siblings, Placement.After(a)).position)
        assertEquals(3.0, Ordering.place(siblings, Placement.After(b)).position)
        assertEquals(1.0, Ordering.place(emptyList(), Placement.End).position)
    }

    @Test
    fun `places before a sibling`() {
        assertEquals(0.0, Ordering.place(siblings, Placement.Before(a)).position)
        assertEquals(1.5, Ordering.place(siblings, Placement.Before(b)).position)
        assertFailsWith<IllegalArgumentException> { Ordering.place(siblings, Placement.Before(Uuid.random())) }
    }

    @Test
    fun `renumbers when the gap becomes too small`() {
        // Keep inserting directly after `a`: the gap halves every time until it is too small.
        var current = siblings
        var result = Ordering.place(current, Placement.After(a))
        while (result.renumbered.isEmpty() && current.size < 100) {
            current = current + (Uuid.random() to result.position)
            result = Ordering.place(current, Placement.After(a))
        }
        assertTrue(result.renumbered.isNotEmpty(), "Expected a renumbering after repeated inserts in one spot")
        assertEquals(2.0, result.position)
        assertEquals(1.0, result.renumbered[a])
    }

    @Test
    fun `an unknown sibling is refused`() {
        assertFailsWith<IllegalArgumentException> { Ordering.place(siblings, Placement.After(Uuid.random())) }
    }
}
