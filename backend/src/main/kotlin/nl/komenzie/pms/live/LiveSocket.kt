package nl.komenzie.pms.live

import io.quarkus.security.Authenticated
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.websockets.next.HttpUpgradeCheck
import io.quarkus.websockets.next.OnClose
import io.quarkus.websockets.next.OnOpen
import io.quarkus.websockets.next.OnTextMessage
import io.quarkus.websockets.next.OpenConnections
import io.quarkus.websockets.next.WebSocket
import io.quarkus.websockets.next.WebSocketConnection
import io.smallrye.mutiny.Uni
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.enterprise.event.TransactionPhase
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.pmsSession
import nl.komenzie.pms.shared.access.AccessSubject
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.live.LiveClientMessage
import nl.komenzie.pms.shared.live.LiveServerMessage
import nl.komenzie.pms.space.AccessService
import org.jboss.logging.Logger
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.toJavaUuid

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

/**
 * Keeps track of who is connected and pushes every committed change to the connections that may
 * see it.
 */
@ApplicationScoped
class LiveHub(
    private val access: AccessService,
    private val connections: OpenConnections,
) {
    private val log = Logger.getLogger(LiveHub::class.java)
    private val subjects = ConcurrentHashMap<String, AccessSubject>()

    fun register(
        connectionId: String,
        userId: UUID,
        isAdmin: Boolean,
    ): AccessSubject = access.subjectOf(userId, isAdmin).also { subjects[connectionId] = it }

    fun unregister(connectionId: String) {
        subjects.remove(connectionId)
    }

    @Transactional
    fun latestSeq(): Long = ChangeEventEntity.find("order by seq desc").firstResult()?.seq ?: 0

    /** Everything the connection missed after [afterSeq], or a request to reload everything. */
    @Transactional
    fun resume(
        connectionId: String,
        afterSeq: Long,
    ): LiveServerMessage {
        val subject = subjects[connectionId] ?: return LiveServerMessage.ResyncRequired(latestSeq())
        val oldest = ChangeEventEntity.find("order by seq asc").firstResult()?.seq ?: return LiveServerMessage.Changes(emptyList())
        if (afterSeq < oldest - 1) return LiveServerMessage.ResyncRequired(latestSeq())
        val missed = ChangeEventEntity.list("seq > ?1 order by seq", afterSeq)
        if (missed.size > MAX_RESUME_EVENTS) return LiveServerMessage.ResyncRequired(latestSeq())
        return LiveServerMessage.Changes(missed.filter { canSee(subject, it.entityType, it.spaceId, it.userId) }.map { it.toDto() })
    }

    fun onChange(
        @Observes(during = TransactionPhase.AFTER_SUCCESS) change: PublishedChange,
    ) {
        val event = change.event
        // Access rules may have changed: reload them before deciding who sees this event.
        if (event.entityType == EntityType.SPACE || event.entityType == EntityType.SPACE_GRANT) access.invalidate()
        if (event.entityType == EntityType.DIRECTORY_GROUP || event.entityType == EntityType.USER) refreshSubjects()

        val text = LiveSocket.encode(LiveServerMessage.Changes(listOf(event)))
        val spaceId = event.spaceId?.toJavaUuid()
        for (connection in connections.findByEndpointId(LiveSocket.ENDPOINT_ID)) {
            val subject = subjects[connection.id()] ?: continue
            if (canSee(subject, event.entityType, spaceId, change.audienceUserId)) {
                connection.sendText(text).subscribe().with({}, { log.debugf(it, "Could not push to connection %s", connection.id()) })
            }
        }
    }

    private fun canSee(
        subject: AccessSubject,
        entityType: EntityType,
        spaceId: UUID?,
        audienceUserId: UUID?,
    ): Boolean =
        when {
            audienceUserId != null -> audienceUserId.toShared() == subject.userId
            spaceId == null -> true
            entityType in DEFINITIONS -> access.canSeeDefinitionsOf(spaceId, subject)
            else -> access.levelIn(spaceId, subject) != null
        }

    private fun refreshSubjects() {
        subjects.replaceAll { _, subject -> access.subjectOf(subject.userId.toJavaUuid(), subject.isAdmin) }
    }

    private companion object {
        const val MAX_RESUME_EVENTS = 1000

        /** Definitions are visible below their owner space too. */
        val DEFINITIONS = setOf(EntityType.WORKFLOW, EntityType.PROPERTY_DEFINITION)
    }
}

/**
 * Rejects WebSocket upgrades from other origins (cross-site WebSocket hijacking). The SameSite
 * session cookie already prevents this in browsers; this is a second line of defence.
 */
@ApplicationScoped
class SameOriginUpgradeCheck : HttpUpgradeCheck {
    override fun perform(context: HttpUpgradeCheck.HttpUpgradeContext): Uni<HttpUpgradeCheck.CheckResult> {
        val origin = context.httpRequest().getHeader("Origin") ?: return HttpUpgradeCheck.CheckResult.permitUpgrade()
        val host = context.httpRequest().getHeader("Host")
        val originAuthority = runCatching { URI(origin).authority }.getOrNull()
        return if (originAuthority != null && originAuthority.equals(host, ignoreCase = true)) {
            HttpUpgradeCheck.CheckResult.permitUpgrade()
        } else {
            HttpUpgradeCheck.CheckResult.rejectUpgrade(403)
        }
    }
}
