package nl.komenzie.pms.live

import io.quarkus.test.common.http.TestHTTPResource
import io.quarkus.test.junit.QuarkusTest
import io.quarkus.websockets.next.BasicWebSocketConnector
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.live.LiveClientMessage
import nl.komenzie.pms.shared.live.LiveServerMessage
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.net.URI
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@QuarkusTest
class LiveSocketTest {
    @TestHTTPResource("/")
    lateinit var baseUri: URI

    private fun connect(
        token: String?,
        messages: LinkedBlockingQueue<LiveServerMessage>,
    ) = BasicWebSocketConnector
        .create()
        .baseUri(baseUri)
        .path(ApiPaths.LIVE_SOCKET)
        .apply { if (token != null) addHeader("Cookie", "$SESSION_COOKIE=$token") }
        .onTextMessage { _, text -> messages.add(PmsJson.decodeFromString(LiveServerMessage.serializer(), text)) }
        .connectAndAwait()

    private fun LinkedBlockingQueue<LiveServerMessage>.next(): LiveServerMessage =
        poll(10, TimeUnit.SECONDS) ?: error("No message within 10 seconds")

    /** Every change event that arrives, in order (fails after 10 quiet seconds). */
    private fun LinkedBlockingQueue<LiveServerMessage>.events() =
        generateSequence { next() }.filterIsInstance<LiveServerMessage.Changes>().flatMap { it.events }

    @Test
    fun `changes are pushed to connected clients after commit`() {
        val token = devLogin()
        val messages = LinkedBlockingQueue<LiveServerMessage>()
        val connection = connect(token, messages)
        try {
            val welcome = messages.next() as LiveServerMessage.Welcome

            val name = "Live ${UUID.randomUUID()}"
            val id =
                given()
                    .cookie(SESSION_COOKIE, token)
                    .contentType(ContentType.JSON)
                    .body("""{"parentId":"${WellKnownIds.GLOBAL_SPACE}","name":"$name"}""")
                    .post(ApiPaths.BASE + ApiPaths.SPACES)
                    .then()
                    .statusCode(201)
                    .extract()
                    .path<String>("id")

            val event = messages.events().first { it.entityId.toString() == id }
            assertEquals(EntityType.SPACE, event.entityType)
            assertEquals(ChangeOperation.CREATED, event.operation)
            assertTrue(event.seq > welcome.latestSeq)
            assertTrue(event.data.toString().contains(name))

            // A client that reconnects can catch up from the last seq it saw.
            connection.sendTextAndAwait(PmsJson.encodeToString(LiveClientMessage.serializer(), LiveClientMessage.Resume(welcome.latestSeq)))
            val resumed = messages.events().first { it.seq == event.seq }
            assertEquals(event, resumed)
        } finally {
            connection.closeAndAwait()
        }
    }

    @Test
    fun `people only receive changes they may see`() {
        val admin = devLogin()
        val visible = newSpace(admin)
        val hidden = newSpace(admin)
        val user = regularUser()
        grant(admin, visible, """{"type":"USER","userId":"${user.id}"}""", "VIEW")
        val messages = LinkedBlockingQueue<LiveServerMessage>()
        val connection = connect(user.token, messages)
        try {
            messages.next()
            val secret = newTask(admin, newList(admin, hidden))
            val shown = newTask(admin, newList(admin, visible))

            val taskEvents =
                messages.events().filter { it.entityType == EntityType.TASK }.first {
                    it.entityId == shown ||
                        it.entityId == secret
                }
            assertEquals(shown, taskEvents.entityId)
            assertTrue(taskEvents.data.toString().contains("\"listId\""))
        } finally {
            connection.closeAndAwait()
        }
    }

    @Test
    fun `answers pings`() {
        val messages = LinkedBlockingQueue<LiveServerMessage>()
        val connection = connect(devLogin(), messages)
        try {
            messages.next()
            connection.sendTextAndAwait(PmsJson.encodeToString(LiveClientMessage.serializer(), LiveClientMessage.Ping))
            assertEquals(LiveServerMessage.Pong, messages.next())
        } finally {
            connection.closeAndAwait()
        }
    }

    @Test
    fun `connections without a session are refused`() {
        assertThrows<Exception> { connect(null, LinkedBlockingQueue()) }
    }
}
