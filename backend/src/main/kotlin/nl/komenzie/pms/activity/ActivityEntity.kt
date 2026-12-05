package nl.komenzie.pms.activity

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.newId
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

/** History entry; see `ActivityTypes` in :shared for the known types. */
@Entity
@Table(name = "activity")
class ActivityEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<ActivityEntity, UUID>

    @Id
    var id: UUID = newId()
    var occurredAt: Instant = Instant.now()
    var actorId: UUID? = null
    lateinit var spaceId: UUID
    var listId: UUID? = null
    var taskId: UUID? = null
    lateinit var type: String

    /** Raw JSON object. */
    @JdbcTypeCode(SqlTypes.JSON)
    var data: String = "{}"
}
