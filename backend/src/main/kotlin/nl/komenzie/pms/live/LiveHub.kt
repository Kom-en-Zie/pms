package nl.komenzie.pms.live

import io.quarkus.websockets.next.OpenConnections
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.enterprise.event.TransactionPhase
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.access.AccessSubject
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.live.LiveServerMessage
import nl.komenzie.pms.space.AccessService
import org.jboss.logging.Logger
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.uuid.toJavaUuid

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
