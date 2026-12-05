package nl.komenzie.pms.live

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Event
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeEventDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID
import kotlin.time.toKotlinInstant

@Entity
@Table(name = "change_event")
class ChangeEventEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<ChangeEventEntity, Long>

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var seq: Long? = null
    var occurredAt: Instant = Instant.now()
    var actorId: UUID? = null
    var spaceId: UUID? = null

    /** Set for events only one user may see. */
    var userId: UUID? = null

    @Enumerated(EnumType.STRING)
    lateinit var entityType: EntityType
    lateinit var entityId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var operation: ChangeOperation

    /** Raw JSON (the entity's DTO), optional. */
    @JdbcTypeCode(SqlTypes.JSON)
    var data: String? = null

    fun toDto() =
        ChangeEventDto(
            seq = seq!!,
            occurredAt = occurredAt.toKotlinInstant(),
            actorId = actorId?.toShared(),
            spaceId = spaceId?.toShared(),
            entityType = entityType,
            entityId = entityId.toShared(),
            operation = operation,
            data = data?.let { PmsJson.parseToJsonElement(it) },
        )
}

/** Fired (CDI event) for every stored change; observers act on it after the commit. */
data class PublishedChange(
    val event: ChangeEventDto,
    /** Only this user may see the change; null means "everyone who can view [ChangeEventDto.spaceId]". */
    val audienceUserId: UUID?,
)

/**
 * Records data changes so open clients can update live.
 *
 * Call it in the same transaction as the change itself. The event is stored in `change_event`
 * (so reconnecting clients can catch up) and pushed to WebSocket clients **after** the transaction
 * commits, so nobody ever sees a change that was rolled back.
 */
@ApplicationScoped
class ChangePublisher(
    private val events: Event<PublishedChange>,
) {
    /**
     * @param spaceId the space whose viewers should get the event. For a deleted space, pass its
     *   parent: the deleted space no longer exists to check access against.
     * @param audienceUserId restrict the event to one user (e.g. their notifications).
     */
    @Transactional(Transactional.TxType.MANDATORY)
    fun publish(
        entityType: EntityType,
        entityId: UUID,
        operation: ChangeOperation,
        spaceId: UUID?,
        actorId: UUID?,
        data: JsonElement? = null,
        audienceUserId: UUID? = null,
    ): ChangeEventDto {
        val entity =
            ChangeEventEntity().also {
                it.entityType = entityType
                it.entityId = entityId
                it.operation = operation
                it.spaceId = spaceId
                it.actorId = actorId
                it.userId = audienceUserId
                it.data = data?.toString()
            }
        entity.persistAndFlush()
        val dto = entity.toDto()
        events.fire(PublishedChange(dto, audienceUserId))
        return dto
    }
}
