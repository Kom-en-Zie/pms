package nl.komenzie.pms.view

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.AuditedEntity
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.shared.view.ViewType
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.util.UUID

@Entity
@Table(name = "saved_view")
class SavedViewEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<SavedViewEntity, UUID>

    @Id
    var id: UUID = newId()
    var spaceId: UUID? = null
    var listId: UUID? = null
    var ownerUserId: UUID? = null
    lateinit var name: String

    @Enumerated(EnumType.STRING)
    lateinit var type: ViewType

    /** Raw JSON object. */
    @JdbcTypeCode(SqlTypes.JSON)
    var config: String = "{}"
    var position: Double = 0.0
}
