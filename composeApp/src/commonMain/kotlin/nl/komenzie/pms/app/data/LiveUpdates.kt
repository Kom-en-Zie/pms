package nl.komenzie.pms.app.data

import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeEventDto
import nl.komenzie.pms.shared.live.LiveClientMessage
import nl.komenzie.pms.shared.live.LiveServerMessage
import kotlin.time.Duration.Companion.seconds

enum class LiveConnection { CONNECTING, CONNECTED, DISCONNECTED }

/**
 * Keeps a WebSocket to the server open (reconnecting with back-off) and turns its messages into
 * flows. After a reconnect it asks for the events it missed (protocol on `LiveServerMessage`).
 */
class LiveUpdates(
    private val api: ApiClient,
) {
    private val _connection = MutableStateFlow(LiveConnection.CONNECTING)
    val connection: StateFlow<LiveConnection> = _connection

    private val _changes = MutableSharedFlow<ChangeEventDto>(extraBufferCapacity = 256)
    val changes: SharedFlow<ChangeEventDto> = _changes

    /** Emitted when missed events are no longer available: reload everything on screen. */
    private val _resyncRequired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val resyncRequired: SharedFlow<Unit> = _resyncRequired

    private var lastSeq: Long? = null

    fun start(scope: CoroutineScope): Job =
        scope.launch {
            var backoff = 1.seconds
            while (isActive) {
                _connection.value = LiveConnection.CONNECTING
                try {
                    api.http.webSocket(api.liveSocketUrl) {
                        _connection.value = LiveConnection.CONNECTED
                        backoff = 1.seconds
                        for (frame in incoming) {
                            if (frame !is Frame.Text) continue
                            val message =
                                runCatching {
                                    PmsJson.decodeFromString(
                                        LiveServerMessage.serializer(),
                                        frame.readText(),
                                    )
                                }.getOrNull()
                            when (message) {
                                is LiveServerMessage.Welcome -> {
                                    val seen = lastSeq
                                    if (seen != null && seen < message.latestSeq) {
                                        send(
                                            Frame.Text(
                                                PmsJson.encodeToString(LiveClientMessage.serializer(), LiveClientMessage.Resume(seen)),
                                            ),
                                        )
                                    } else {
                                        lastSeq = message.latestSeq
                                    }
                                }

                                is LiveServerMessage.Changes -> {
                                    for (event in message.events) {
                                        if (event.seq <= (lastSeq ?: 0)) continue
                                        lastSeq = event.seq
                                        _changes.emit(event)
                                    }
                                }

                                is LiveServerMessage.ResyncRequired -> {
                                    lastSeq = message.latestSeq
                                    _resyncRequired.emit(Unit)
                                }

                                LiveServerMessage.Pong, null -> {
                                    Unit
                                }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Offline, server restart, session expired: try again below.
                }
                _connection.value = LiveConnection.DISCONNECTED
                delay(backoff)
                backoff = (backoff * 2).coerceAtMost(30.seconds)
            }
        }
}
