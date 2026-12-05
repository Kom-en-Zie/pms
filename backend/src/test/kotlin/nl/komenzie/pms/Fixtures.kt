package nl.komenzie.pms

import io.quarkus.narayana.jta.QuarkusTransaction
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.space.SpaceEntity
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.workflow.StageEntity
import java.util.UUID

/** Creates test data, each call in its own committed transaction. Names are fictional. */
object Fixtures {
    val defaultWorkflow: UUID = WellKnownIds.DEFAULT_WORKFLOW.toJava()

    fun space(
        name: String = "Space ${UUID.randomUUID()}",
        parentId: UUID = WellKnownIds.GLOBAL_SPACE.toJava(),
    ): UUID =
        QuarkusTransaction.requiringNew().call {
            SpaceEntity()
                .also {
                    it.parentId = parentId
                    it.name = name
                }.also { it.persist() }
                .id
        }

    fun list(
        spaceId: UUID,
        kind: TaskListKind = TaskListKind.SECTION,
        workflowId: UUID = defaultWorkflow,
    ): UUID =
        QuarkusTransaction.requiringNew().call {
            TaskListEntity()
                .also {
                    it.spaceId = spaceId
                    it.kind = kind
                    it.name = "List ${UUID.randomUUID()}"
                    it.workflowId = workflowId
                }.also { it.persist() }
                .id
        }

    fun firstStage(workflowId: UUID = defaultWorkflow): UUID =
        QuarkusTransaction.requiringNew().call {
            StageEntity.ofWorkflow(workflowId).first().id
        }

    fun task(
        listId: UUID,
        parentTaskId: UUID? = null,
        description: String = "",
        stageId: UUID = firstStage(),
    ): UUID =
        QuarkusTransaction.requiringNew().call {
            TaskEntity()
                .also {
                    it.listId = listId
                    it.parentTaskId = parentTaskId
                    it.stageId = stageId
                    it.title = "Task ${UUID.randomUUID()}"
                    it.description = description
                }.also { it.persist() }
                .id
        }
}
