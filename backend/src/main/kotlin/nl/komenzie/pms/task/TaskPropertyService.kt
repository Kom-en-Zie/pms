package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.attachment.TaskAttachmentIndexer
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.property.PropertyValueChecker
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import java.time.Instant
import java.util.UUID

/** The property values of a task. */
@ApplicationScoped
class TaskPropertyService(
    private val guards: Guards,
    private val values: PropertyValueChecker,
    private val indexer: TaskAttachmentIndexer,
    private val activity: ActivityService,
    private val publisher: TaskPublisher,
    private val db: Db,
) {
    @Transactional
    fun setProperty(
        id: UUID,
        propertyId: UUID,
        value: PropertyValue,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        values.check(values.definitionsFor(list.spaceId), propertyId, value, "value")
        val previous = TaskPropertyValueEntity.findById(TaskPropertyValueId(id, propertyId))?.value
        putValue(id, propertyId, value, caller.userId)
        task.updatedBy = caller.userId
        task.updatedAt = Instant.now()
        db.flush()
        indexer.reindex(id)
        activity.record(
            ActivityTypes.TASK_PROPERTY_CHANGED,
            caller.userId,
            list.spaceId,
            list.id,
            id,
            buildJsonObject {
                put("propertyId", propertyId.toString())
                put("from", previous?.let { PmsJson.parseToJsonElement(it) } ?: kotlinx.serialization.json.JsonNull)
                put("to", PmsJson.encodeToJsonElement(PropertyValue.serializer(), value))
            },
        )
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun clearProperty(
        id: UUID,
        propertyId: UUID,
        caller: Caller,
    ): TaskDto {
        val (task, list) = guards.task(id, caller, PermissionLevel.EDIT)
        if (ListPropertyEntity
                .findById(
                    nl.komenzie.pms.property
                        .ListPropertyId(list.id, propertyId),
                )?.let { it.enabled && it.required } ==
            true
        ) {
            throw ValidationProblem(listOf(ValidationError("value", ValidationError.REQUIRED)))
        }
        if (TaskPropertyValueEntity.deleteById(TaskPropertyValueId(id, propertyId))) {
            task.updatedAt = Instant.now()
            db.flush()
            indexer.reindex(id)
        }
        return publisher.publish(task, list.spaceId, ChangeOperation.UPDATED, caller)
    }
}
