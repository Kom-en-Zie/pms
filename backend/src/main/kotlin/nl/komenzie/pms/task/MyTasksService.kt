package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.shared.task.MyTaskDto
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.space.SpaceEntity
import nl.komenzie.pms.workflow.StageEntity
import java.time.Instant
import java.util.UUID

/** The tasks assigned to someone, across all lists they can see. */
@ApplicationScoped
class MyTasksService(
    private val guards: Guards,
    private val mapper: TaskMapper,
) {
    /**
     * Tasks assigned to [userId] (by default the caller) in lists the caller can see: open ones
     * first by due date, then the ones completed in the last week when [includeCompleted].
     */
    @Transactional
    fun assignedTo(
        caller: Caller,
        includeCompleted: Boolean,
        userId: UUID = caller.userId,
    ): List<MyTaskDto> {
        val ids = TaskAssigneeEntity.list("id.userId", userId).map { it.id.taskId!! }
        if (ids.isEmpty()) return emptyList()
        val recent = Instant.now().minus(java.time.Duration.ofDays(7))
        val tasks =
            TaskEntity
                .list("id in ?1 and archivedAt is null", ids)
                .filter { it.completedAt == null || (includeCompleted && it.completedAt!!.isAfter(recent)) }
        val lists = TaskListEntity.list("id in ?1", tasks.map { it.listId }.toSet().ifEmpty { setOf(UUID(0, 0)) }).associateBy { it.id }
        val visible = tasks.filter { task -> lists[task.listId]?.let { guards.level(it.spaceId, caller) } != null }
        val spaces =
            SpaceEntity
                .list(
                    "id in ?1",
                    lists.values
                        .map { it.spaceId }
                        .toSet()
                        .ifEmpty { setOf(UUID(0, 0)) },
                ).associateBy { it.id }
        val stages = StageEntity.list("id in ?1", visible.map { it.stageId }.toSet().ifEmpty { setOf(UUID(0, 0)) }).associateBy { it.id }
        val workflowStages =
            StageEntity
                .list(
                    "workflowId in ?1 and archivedAt is null",
                    lists.values
                        .map { it.workflowId }
                        .toSet()
                        .ifEmpty { setOf(UUID(0, 0)) },
                ).groupBy { it.workflowId }
                .mapValues { (_, all) -> all.sortedBy { it.position }.map { it.toDto() } }
        val dtos = mapper.toDtos(visible).associateBy { it.id.toJava() }
        return visible
            .sortedWith(
                compareBy(
                    { it.completedAt != null },
                    { it.dueDate ?: java.time.LocalDate.MAX },
                    { it.priority?.ordinal ?: 9 },
                    { it.number },
                ),
            ).map { task ->
                val list = lists.getValue(task.listId)
                MyTaskDto(
                    task = dtos.getValue(task.id),
                    listName = list.name,
                    spaceId = list.spaceId.toShared(),
                    spaceName = spaces[list.spaceId]?.name ?: "",
                    stage = stages.getValue(task.stageId).toDto(),
                    stages = workflowStages[list.workflowId].orEmpty(),
                )
            }
    }
}
