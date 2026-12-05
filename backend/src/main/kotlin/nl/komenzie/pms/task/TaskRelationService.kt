package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.task.CreateRelationRequest
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import java.util.UUID

/** Relations between tasks (blocks, relates to, duplicates). */
@ApplicationScoped
class TaskRelationService(
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Relations from and to the task, limited to tasks the caller can see. */
    @Transactional
    fun relations(
        id: UUID,
        caller: Caller,
    ): List<TaskRelationDto> {
        guards.task(id, caller, PermissionLevel.VIEW)
        return TaskRelationEntity
            .list("fromTaskId = ?1 or toTaskId = ?1", id)
            .filter { canSee(if (it.fromTaskId == id) it.toTaskId else it.fromTaskId, caller) }
            .map { it.toDto() }
    }

    @Transactional
    fun addRelation(
        id: UUID,
        request: CreateRelationRequest,
        caller: Caller,
    ): TaskRelationDto {
        val source = guards.task(id, caller, PermissionLevel.EDIT)
        val targetId = request.toTaskId.toJava()
        if (targetId == id) throw ValidationProblem(listOf(ValidationError("toTaskId", "same_task")))
        guards.task(targetId, caller, PermissionLevel.VIEW)
        if (TaskRelationEntity.count("fromTaskId = ?1 and toTaskId = ?2 and type = ?3", id, targetId, request.type) > 0) {
            throw ConflictProblem("relation.exists", "These tasks are already related this way")
        }
        val relation =
            TaskRelationEntity().also {
                it.fromTaskId = id
                it.toTaskId = targetId
                it.type = request.type
                it.createdBy = caller.userId
            }
        relation.persist()
        db.flush()
        changes.publish(
            EntityType.TASK_RELATION,
            relation.id,
            ChangeOperation.CREATED,
            source.spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(TaskRelationDto.serializer(), relation.toDto()),
        )
        return relation.toDto()
    }

    @Transactional
    fun deleteRelation(
        id: UUID,
        relationId: UUID,
        caller: Caller,
    ) {
        val source = guards.task(id, caller, PermissionLevel.EDIT)
        val relation =
            TaskRelationEntity.findById(relationId)?.takeIf { it.fromTaskId == id || it.toTaskId == id }
                ?: throw NotFoundProblem("relation.not_found")
        relation.delete()
        db.flush()
        changes.publish(EntityType.TASK_RELATION, relationId, ChangeOperation.DELETED, source.spaceId, caller.userId)
    }

    private fun canSee(
        taskId: UUID,
        caller: Caller,
    ): Boolean = runCatching { guards.task(taskId, caller, PermissionLevel.VIEW) }.isSuccess
}
