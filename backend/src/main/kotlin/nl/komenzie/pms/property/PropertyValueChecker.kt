package nl.komenzie.pms.property

import jakarta.enterprise.context.ApplicationScoped
import nl.komenzie.pms.attachment.AttachmentEntity
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.property.PropertyValueValidation
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.user.AppUserEntity
import java.util.UUID

/** Validates property values for tasks in a space: the shared rules plus database lookups. */
@ApplicationScoped
class PropertyValueChecker(
    private val properties: PropertyService,
) {
    /** The definitions usable in [spaceId], by id (archived ones excluded). */
    fun definitionsFor(spaceId: UUID): Map<UUID, PropertyDefinitionDto> = properties.availableIn(spaceId).associateBy { it.id.toJava() }

    fun check(
        definitions: Map<UUID, PropertyDefinitionDto>,
        propertyId: UUID,
        value: PropertyValue,
        field: String,
    ): PropertyDefinitionDto {
        val definition = definitions[propertyId] ?: throw ValidationProblem(listOf(ValidationError(field, "property_not_available")))
        PropertyValueValidation.validate(definition, value, field).throwIfAny()
        when (value) {
            is PropertyValue.Users -> {
                val ids = value.userIds.map { it.toJava() }.toSet()
                if (ids.isNotEmpty() && AppUserEntity.count("id in ?1 and isActive = true", ids) != ids.size.toLong()) {
                    throw ValidationProblem(listOf(ValidationError(field, "unknown_user")))
                }
            }

            is PropertyValue.Attachments -> {
                val ids = value.attachmentIds.map { it.toJava() }.toSet()
                if (ids.isNotEmpty() && AttachmentEntity.count("id in ?1 and deletedAt is null", ids) != ids.size.toLong()) {
                    throw ValidationProblem(listOf(ValidationError(field, "unknown_attachment")))
                }
            }

            else -> {
                Unit
            }
        }
        return definition
    }
}
