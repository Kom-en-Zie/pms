package nl.komenzie.pms.shared.live

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlin.time.Instant
import kotlin.uuid.Uuid

/** What kind of record changed. */
@Serializable
enum class EntityType {
    SPACE,
    SPACE_GRANT,
    SPACE_SETTING,
    WORKFLOW,
    PROPERTY_DEFINITION,
    TASK_LIST,
    TASK,
    TASK_RELATION,
    COMMENT,
    ATTACHMENT,
    SAVED_VIEW,
    EXTERNAL_LINK,
    USER,
    DIRECTORY_GROUP,
    NOTIFICATION,
}

@Serializable
enum class ChangeOperation { CREATED, UPDATED, DELETED }

/**
 * One data change, as stored in `change_event` and pushed over the WebSocket.
 *
 * `data` optionally carries the new state as the entity's DTO (e.g. a `SpaceDto` for SPACE), so a
 * client can update without a request. Clients must cope with it being absent: then they refetch
 * the entity (or ignore it if it isn't on screen).
 */
@Serializable
data class ChangeEventDto(
    /** Strictly increasing. Clients remember the last one they handled. */
    val seq: Long,
    val occurredAt: Instant,
    val actorId: Uuid? = null,
    /** The space the entity is in; null for changes that aren't tied to a space. */
    val spaceId: Uuid? = null,
    val entityType: EntityType,
    val entityId: Uuid,
    val operation: ChangeOperation,
    val data: JsonElement? = null,
)

/**
 * Messages from the server on the live WebSocket ([nl.komenzie.pms.shared.api.ApiPaths.LIVE_SOCKET]).
 *
 * Protocol:
 * 1. The client connects (the session cookie authenticates the upgrade request).
 * 2. The server sends [Welcome] with the latest `seq`.
 * 3. A client that was connected before sends [LiveClientMessage.Resume] with the last `seq` it
 *    handled. The server replies with the missed [Changes], or [ResyncRequired] if they are no
 *    longer available. Then the client must reload what it shows.
 * 4. From then on, the server pushes [Changes] as they happen. The client ignores events with a
 *    `seq` it has already handled.
 */
@Serializable
sealed interface LiveServerMessage {
    @Serializable
    @SerialName("welcome")
    data class Welcome(
        val userId: Uuid,
        val latestSeq: Long,
    ) : LiveServerMessage

    @Serializable
    @SerialName("changes")
    data class Changes(
        val events: List<ChangeEventDto>,
    ) : LiveServerMessage

    @Serializable
    @SerialName("resync_required")
    data class ResyncRequired(
        val latestSeq: Long,
    ) : LiveServerMessage

    @Serializable
    @SerialName("pong")
    data object Pong : LiveServerMessage
}

@Serializable
sealed interface LiveClientMessage {
    @Serializable
    @SerialName("resume")
    data class Resume(
        val afterSeq: Long,
    ) : LiveClientMessage

    /** Keeps the connection alive through proxies that drop idle connections. */
    @Serializable
    @SerialName("ping")
    data object Ping : LiveClientMessage
}
