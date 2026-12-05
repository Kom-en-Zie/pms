package nl.komenzie.pms.property

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toJsonText
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.property.CreateOptionRequest
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.property.UpdateOptionRequest
import nl.komenzie.pms.task.TaskPropertyValueEntity
import java.time.Instant
import java.util.UUID

/** The options of select and multi-select properties. */
@ApplicationScoped
class PropertyOptionService(
    private val db: Db,
    private val properties: PropertyService,
) {
    @Transactional
    fun addOption(
        id: UUID,
        request: CreateOptionRequest,
        caller: Caller,
    ): PropertyDefinitionDto {
        request.validate().throwIfAny()
        val property = properties.load(id, caller, manage = true)
        requireSelect(property)
        val options = PropertyOptionEntity.list("propertyId", id)
        requireUniqueLabel(options, request.label)
        val (position, _) = place(options, request.placement, { it.id }, { it.position }, { o, p -> o.position = p })
        PropertyOptionEntity()
            .also {
                it.propertyId = id
                it.label = request.label.trim()
                it.color = request.color
                it.position = position
            }.persist()
        db.flush()
        return properties.publish(property, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun updateOption(
        id: UUID,
        optionId: UUID,
        request: UpdateOptionRequest,
        caller: Caller,
    ): PropertyDefinitionDto {
        request.validate().throwIfAny()
        val property = properties.load(id, caller, manage = true)
        val options = PropertyOptionEntity.list("propertyId", id)
        val option = options.firstOrNull { it.id == optionId } ?: throw NotFoundProblem("option.not_found")
        request.label?.trim()?.takeIf { it != option.label }?.let {
            requireUniqueLabel(options - option, it)
            option.label = it
        }
        request.color?.let { option.color = it.value }
        request.archived?.let { option.archivedAt = if (it) option.archivedAt ?: Instant.now() else null }
        option.updatedAt = Instant.now()
        db.flush()
        return properties.publish(property, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun moveOption(
        id: UUID,
        optionId: UUID,
        placement: Placement,
        caller: Caller,
    ): PropertyDefinitionDto {
        val property = properties.load(id, caller, manage = true)
        val options = PropertyOptionEntity.list("propertyId", id)
        val option = options.firstOrNull { it.id == optionId } ?: throw NotFoundProblem("option.not_found")
        option.position = place(options - option, placement, { it.id }, { it.position }, { o, p -> o.position = p }).first
        db.flush()
        return properties.publish(property, ChangeOperation.UPDATED, caller)
    }

    /** Deletes an option and removes it from every task. Archive it instead to keep existing values. */
    @Transactional
    fun deleteOption(
        id: UUID,
        optionId: UUID,
        caller: Caller,
    ): PropertyDefinitionDto {
        val property = properties.load(id, caller, manage = true)
        val option = PropertyOptionEntity.findById(optionId)?.takeIf { it.propertyId == id } ?: throw NotFoundProblem("option.not_found")
        val shared = optionId.toShared()
        val affected = ArrayList<UUID>()
        for (row in TaskPropertyValueEntity.list("id.propertyId", id)) {
            when (val value = PmsJson.decodeFromString(PropertyValue.serializer(), row.value)) {
                is PropertyValue.Select -> {
                    if (value.optionId == shared) {
                        row.delete()
                        affected += row.id.taskId!!
                    }
                }

                is PropertyValue.MultiSelect -> {
                    if (shared in value.optionIds) {
                        row.value = PropertyValue.serializer().toJsonText(PropertyValue.MultiSelect(value.optionIds - shared))
                        affected += row.id.taskId!!
                    }
                }

                else -> {
                    Unit
                }
            }
        }
        option.delete()
        db.flush()
        properties.publishTasks(affected, caller)
        return properties.publish(property, ChangeOperation.UPDATED, caller)
    }

    private fun requireSelect(property: PropertyDefinitionEntity) {
        if (property.type != PropertyType.SELECT && property.type != PropertyType.MULTI_SELECT) {
            throw ConflictProblem("property.no_options", "Only SELECT and MULTI_SELECT properties have options")
        }
    }

    private fun requireUniqueLabel(
        options: List<PropertyOptionEntity>,
        label: String,
    ) {
        if (options.any { it.archivedAt == null && it.label.equals(label.trim(), ignoreCase = true) }) {
            throw ConflictProblem("option.label_taken", "This property already has an option with this label")
        }
    }
}
