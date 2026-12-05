package nl.komenzie.pms.notification

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.shared.link.ExternalLinkProvider
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "notification")
class NotificationEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<NotificationEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var userId: UUID
    lateinit var type: String
    var actorId: UUID? = null
    var spaceId: UUID? = null
    var taskId: UUID? = null

    /** Raw JSON object. */
    @JdbcTypeCode(SqlTypes.JSON)
    var data: String = "{}"
    var createdAt: Instant = Instant.now()
    var readAt: Instant? = null
}

@Entity
@Table(name = "external_link")
class ExternalLinkEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<ExternalLinkEntity, UUID>

    @Id
    var id: UUID = newId()

    @Enumerated(EnumType.STRING)
    lateinit var provider: ExternalLinkProvider
    lateinit var kind: String
    var externalId: String? = null
    var url: String? = null
    var title: String? = null
    var listId: UUID? = null
    var taskId: UUID? = null
    var createdAt: Instant = Instant.now()
    var createdBy: UUID? = null
}
