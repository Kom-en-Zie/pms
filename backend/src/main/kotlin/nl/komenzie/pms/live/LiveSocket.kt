package nl.komenzie.pms.live

import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.websockets.next.OnClose
import io.quarkus.websockets.next.OnOpen
import io.quarkus.websockets.next.OnTextMessage
import io.quarkus.websockets.next.WebSocket
import io.quarkus.websockets.next.WebSocketConnection
import nl.komenzie.pms.common.security.pmsSession
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.LiveClientMessage
import nl.komenzie.pms.shared.live.LiveServerMessage

/**
 * The live-update WebSocket (docs/adr/0011-live-updates-over-websockets.md). The protocol is
 * documented on `LiveServerMessage` in :shared.
 */
@WebSocket(path = ApiPaths.LIVE_SOCKET, endpointId = LiveSocket.ENDPOINT_ID)
@Authenticated
class LiveSocket(
    private val hub: LiveHub,
    private val identity: SecurityIdentity,
) {
    @OnOpen
    fun onOpen(connection: WebSocketConnection): String {
        val session = identity.pmsSession() ?: error("The live socket needs a PMS session")
        val subject = hub.register(connection.id(), session.userId, session.isAdmin)
        return encode(LiveServerMessage.Welcome(subject.userId, hub.latestSeq()))
    }

    @OnTextMessage
    fun onMessage(
        message: String,
        connection: WebSocketConnection,
    ): String? {
        val parsed = runCatching { PmsJson.decodeFromString(LiveClientMessage.serializer(), message) }.getOrNull() ?: return null
        return when (parsed) {
            is LiveClientMessage.Resume -> encode(hub.resume(connection.id(), parsed.afterSeq))
            LiveClientMessage.Ping -> encode(LiveServerMessage.Pong)
        }
    }

    @OnClose
    fun onClose(connection: WebSocketConnection) = hub.unregister(connection.id())

    companion object {
        const val ENDPOINT_ID = "live"

        fun encode(message: LiveServerMessage): String = PmsJson.encodeToString(LiveServerMessage.serializer(), message)
    }
}
