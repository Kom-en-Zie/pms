package nl.komenzie.pms.shared.settings

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class SettingsResolverTest {
    private val week = SpaceSettings.WEEK_STARTS_ON
    private val workflow = SpaceSettings.DEFAULT_WORKFLOW

    @Test
    fun `the deepest space that sets a key wins`() {
        val globalWorkflow = Uuid.random()
        val mediaWorkflow = Uuid.random()
        val resolver =
            SettingsResolver(
                listOf(
                    mapOf(workflow.key to workflow.encode(globalWorkflow), week.key to week.encode(DayOfWeek.SUNDAY)),
                    mapOf(workflow.key to workflow.encode(mediaWorkflow)),
                    emptyMap(),
                ),
            )

        assertEquals(mediaWorkflow, resolver.get(workflow))
        assertEquals(1, resolver.sourceIndex(workflow))
        assertEquals(DayOfWeek.SUNDAY, resolver.get(week))
        assertEquals(0, resolver.sourceIndex(week))
    }

    @Test
    fun `the code default applies when no space sets a key`() {
        val resolver = SettingsResolver(listOf(emptyMap(), emptyMap()))

        assertEquals(DayOfWeek.MONDAY, resolver.get(week))
        assertNull(resolver.sourceIndex(week))
        assertEquals("Europe/Amsterdam", resolver.get(SpaceSettings.TIME_ZONE))
    }

    @Test
    fun `every key is unique`() {
        assertEquals(
            SpaceSettings.all.size,
            SpaceSettings.all
                .map { it.key }
                .toSet()
                .size,
        )
    }
}
