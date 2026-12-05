package nl.komenzie.pms.list

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.property.ListPropertyId
import nl.komenzie.pms.property.PropertyService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.property.EffectiveProperties
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.UpdateListPropertyRequest
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import java.time.Instant
import java.util.UUID

/** Which properties a list uses: inherited from its space, with per-list switches and requirements. */
@ApplicationScoped
class TaskListPropertyService(
    private val guards: Guards,
    private val properties: PropertyService,
    private val db: Db,
    private val lists: TaskListService,
) {
    /** The properties this list shows, in order. */
    @Transactional
    fun effectiveProperties(
        id: UUID,
        caller: Caller,
    ): List<EffectiveProperty> {
        val list = guards.list(id, caller, PermissionLevel.VIEW)
        return EffectiveProperties.forList(
            properties.availableIn(list.spaceId),
            ListPropertyEntity.list("id.listId", id).map { it.toDto() },
        )
    }

    @Transactional
    fun setProperty(
        id: UUID,
        propertyId: UUID,
        request: UpdateListPropertyRequest,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        if (properties.availableIn(list.spaceId).none { it.id.toJava() == propertyId }) {
            throw ValidationProblem(listOf(ValidationError("propertyId", "property_not_available")))
        }
        val row =
            ListPropertyEntity.findById(ListPropertyId(id, propertyId))
                ?: ListPropertyEntity().also {
                    it.id = ListPropertyId(id, propertyId)
                    it.persist()
                }
        row.enabled = request.enabled
        row.required = request.required
        row.position = request.position
        list.updatedAt = Instant.now()
        db.flush()
        return lists.publish(list, ChangeOperation.UPDATED, caller)
    }

    /** Back to the property's default (shown if it applies to all lists, else not). */
    @Transactional
    fun resetProperty(
        id: UUID,
        propertyId: UUID,
        caller: Caller,
    ): TaskListDto {
        val list = guards.list(id, caller, PermissionLevel.EDIT)
        ListPropertyEntity.deleteById(ListPropertyId(id, propertyId))
        list.updatedAt = Instant.now()
        db.flush()
        return lists.publish(list, ChangeOperation.UPDATED, caller)
    }
}
