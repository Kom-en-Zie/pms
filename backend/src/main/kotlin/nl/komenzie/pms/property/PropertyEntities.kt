package nl.komenzie.pms.property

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
import nl.komenzie.pms.common.persistence.asJsonObject
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.property.ListPropertyDto
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.PropertyOptionDto
import nl.komenzie.pms.shared.property.PropertyType
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "property_definition")
class PropertyDefinitionEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<PropertyDefinitionEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var ownerSpaceId: UUID
    lateinit var name: String
    var description: String = ""

    @Enumerated(EnumType.STRING)
    lateinit var type: PropertyType

    /** Raw JSON object. */
    @JdbcTypeCode(SqlTypes.JSON)
    var config: String = "{}"
    var appliesToAllLists: Boolean = false
    var position: Double = 0.0
    var archivedAt: Instant? = null

    fun toDto(options: List<PropertyOptionEntity>) =
        PropertyDefinitionDto(
            id = id.toShared(),
            ownerSpaceId = ownerSpaceId.toShared(),
            name = name,
            description = description,
            type = type,
            config = config.asJsonObject(),
            appliesToAllLists = appliesToAllLists,
            options = options.filter { it.archivedAt == null }.sortedBy { it.position }.map { it.toDto() },
            position = position,
            archivedAt = archivedAt?.toShared(),
            version = version,
        )
}

@Entity
@Table(name = "property_option")
class PropertyOptionEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<PropertyOptionEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var propertyId: UUID
    lateinit var label: String
    var color: String? = null
    var position: Double = 0.0
    var archivedAt: Instant? = null
    var createdAt: Instant = Instant.now()
    var updatedAt: Instant = Instant.now()

    fun toDto() = PropertyOptionDto(id = id.toShared(), label = label, color = color, position = position)
}

@Embeddable
data class ListPropertyId(
    var listId: UUID? = null,
    var propertyId: UUID? = null,
) : Serializable

@Entity
@Table(name = "list_property")
class ListPropertyEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<ListPropertyEntity, ListPropertyId>

    @EmbeddedId
    lateinit var id: ListPropertyId
    var enabled: Boolean = true
    var required: Boolean = false
    var position: Double? = null

    fun toDto() = ListPropertyDto(propertyId = id.propertyId!!.toShared(), enabled = enabled, required = required, position = position)
}
