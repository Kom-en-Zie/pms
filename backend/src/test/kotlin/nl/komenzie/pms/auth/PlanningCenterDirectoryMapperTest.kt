package nl.komenzie.pms.auth

import kotlinx.serialization.json.jsonObject
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Fictional Planning Center responses, shaped like the JSON:API documents of the real API. */
class PlanningCenterDirectoryMapperTest {
    private fun doc(json: String) = PmsJson.parseToJsonElement(json).jsonObject

    private fun collection(json: String) =
        doc(json).let { JsonApiCollection(JsonApi.resources(it["data"]), JsonApi.resources(it["included"])) }

    private val teams =
        PlanningCenterDirectoryMapper.teamNames(
            collection(
                """{"data":[{"type":"Team","id":"10","attributes":{"name":"Media"}},{"type":"Team","id":"11","attributes":{"name":"Geluid"}}]}""",
            ),
        )

    @Test
    fun `reads the person and their app permissions`() {
        val person =
            PlanningCenterDirectoryMapper.person(
                doc(
                    """{"data":{"type":"Person","id":"123","attributes":{"name":"Test Persoon","avatar":"https://example.org/a.png","site_administrator":true,"people_permissions":"Editor"}}}""",
                ),
            )

        assertEquals("123", person.id)
        assertEquals(
            listOf("organization:Administrator", "people:Editor", "services:Scheduler"),
            PlanningCenterDirectoryMapper.appPermissions(person, "Scheduler").map { it.externalId },
        )
    }

    @Test
    fun `team position assignments become team and position groups`() {
        val groups =
            PlanningCenterDirectoryMapper.teamPositions(
                collection(
                    """
                    {"data":[
                       {"type":"PersonTeamPositionAssignment","id":"1","relationships":{"team_position":{"data":{"type":"TeamPosition","id":"100"}}}},
                       {"type":"PersonTeamPositionAssignment","id":"2","relationships":{"team_position":{"data":{"type":"TeamPosition","id":"101"}}}}
                     ],
                     "included":[
                       {"type":"TeamPosition","id":"100","attributes":{"name":"Camera"},"relationships":{"team":{"data":{"type":"Team","id":"10"}}}},
                       {"type":"TeamPosition","id":"101","attributes":{"name":"Regie"},"relationships":{"team":{"data":{"type":"Team","id":"10"}}}}
                     ]}
                    """,
                ),
                teams,
            )

        assertEquals(listOf("10"), groups.filter { it.kind == DirectoryGroupKind.SERVICES_TEAM }.map { it.externalId })
        val positions = groups.filter { it.kind == DirectoryGroupKind.SERVICES_TEAM_POSITION }
        assertEquals(listOf("Camera", "Regie"), positions.map { it.name })
        assertEquals(setOf("Media"), positions.mapTo(HashSet()) { it.parent!!.name })
    }

    @Test
    fun `team leaders and groups`() {
        val leaders =
            PlanningCenterDirectoryMapper.teamLeaders(
                collection("""{"data":[{"type":"TeamLeader","id":"5","relationships":{"team":{"data":{"type":"Team","id":"11"}}}}]}"""),
                teams,
            )
        assertEquals("Geluid: leiders", leaders.single().name)
        assertEquals(DirectoryGroupKind.SERVICES_TEAM, leaders.single().parent!!.kind)

        val groups =
            PlanningCenterDirectoryMapper.groups(
                collection(
                    """{"data":[{"type":"Membership","id":"7","relationships":{"group":{"data":{"type":"Group","id":"70"}}}}],
                        "included":[{"type":"Group","id":"70","attributes":{"name":"Techniek"}}]}""",
                ),
            )
        assertEquals("Techniek", groups.single().name)
    }
}
