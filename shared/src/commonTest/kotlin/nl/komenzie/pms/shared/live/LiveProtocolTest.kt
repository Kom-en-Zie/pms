package nl.komenzie.pms.shared.live

import nl.komenzie.pms.shared.api.PmsJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlin.uuid.Uuid

class LiveProtocolTest {
    @Test
    fun `server messages round trip with a type tag`() {
        val message: LiveServerMessage =
            LiveServerMessage.Changes(
                listOf(
                    ChangeEventDto(
                        seq = 42,
                        occurredAt = Instant.parse("2026-12-05T10:15:30Z"),
                        spaceId = Uuid.random(),
                        entityType = EntityType.TASK,
                        entityId = Uuid.random(),
                        operation = ChangeOperation.UPDATED,
                    ),
                ),
            )

        val json = PmsJson.encodeToString(LiveServerMessage.serializer(), message)

        assertEquals(true, json.startsWith("""{"type":"changes""""))
        assertEquals(message, PmsJson.decodeFromString(LiveServerMessage.serializer(), json))
    }

    @Test
    fun `client messages use stable tags`() {
        assertEquals("""{"type":"ping"}""", PmsJson.encodeToString(LiveClientMessage.serializer(), LiveClientMessage.Ping))
        assertEquals(
            LiveClientMessage.Resume(7),
            PmsJson.decodeFromString(LiveClientMessage.serializer(), """{"type":"resume","afterSeq":7}"""),
        )
    }
}
