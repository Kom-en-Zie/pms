package nl.komenzie.pms.space

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.AuditedEntity
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.PrincipalType
import nl.komenzie.pms.shared.space.SpaceKind
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "space")
class SpaceEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<SpaceEntity, UUID>

    @Id
    var id: UUID = newId()
    var parentId: UUID? = null

    @Enumerated(EnumType.STRING)
    var kind: SpaceKind = SpaceKind.SPACE
    lateinit var name: String
    var description: String = ""
    var color: String? = null
    var icon: String? = null
    var position: Double = 0.0
    var archivedAt: Instant? = null
}

@Entity
@Table(name = "space_grant")
class SpaceGrantEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<SpaceGrantEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var spaceId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var principalType: PrincipalType
    var userId: UUID? = null
    var groupId: UUID? = null

    @Enumerated(EnumType.STRING)
    lateinit var level: PermissionLevel
    var createdAt: Instant = Instant.now()
    var createdBy: UUID? = null
}

@Embeddable
data class SpaceSettingId(
    var spaceId: UUID? = null,
    var key: String? = null,
) : Serializable

@Entity
@Table(name = "space_setting")
class SpaceSettingEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<SpaceSettingEntity, SpaceSettingId>

    @EmbeddedId
    lateinit var id: SpaceSettingId

    /** Raw JSON, decoded with the matching `SettingKey` from :shared. */
    @JdbcTypeCode(SqlTypes.JSON)
    lateinit var value: String
    var updatedAt: Instant = Instant.now()
    var updatedBy: UUID? = null
}
