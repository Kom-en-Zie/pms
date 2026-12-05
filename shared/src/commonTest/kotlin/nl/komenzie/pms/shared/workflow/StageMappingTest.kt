package nl.komenzie.pms.shared.workflow

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class StageMappingTest {
    private fun stage(
        name: String,
        category: StageCategory,
        position: Double,
    ) = StageDto(Uuid.random(), name, category, null, position)

    private val todo = stage("Te doen", StageCategory.NOT_STARTED, 1.0)
    private val busy = stage("Bezig", StageCategory.IN_PROGRESS, 2.0)
    private val cancelled = stage("Geannuleerd", StageCategory.CANCELLED, 3.0)

    private val reported = stage("Gemeld", StageCategory.NOT_STARTED, 1.0)
    private val ordered = stage("Besteld", StageCategory.IN_PROGRESS, 2.0)
    private val repaired = stage("Gerepareerd", StageCategory.DONE, 3.0)
    private val target = WorkflowDto(Uuid.random(), Uuid.random(), "Reparatie", stages = listOf(reported, ordered, repaired))

    @Test
    fun `stages map by category, else to the initial stage`() {
        val mapping = StageMapping.map(listOf(todo, busy, cancelled), target)

        assertEquals(reported.id, mapping[todo.id])
        assertEquals(ordered.id, mapping[busy.id])
        assertEquals(reported.id, mapping[cancelled.id])
    }

    @Test
    fun `explicit choices win, unknown targets are ignored`() {
        val mapping = StageMapping.map(listOf(todo, busy), target, mapOf(busy.id to repaired.id, todo.id to Uuid.random()))

        assertEquals(repaired.id, mapping[busy.id])
        assertEquals(reported.id, mapping[todo.id])
    }
}
