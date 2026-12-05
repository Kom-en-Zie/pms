package nl.komenzie.pms.schema

import io.quarkus.narayana.jta.QuarkusTransaction
import io.quarkus.test.junit.QuarkusTest
import nl.komenzie.pms.Fixtures
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.space.SpaceEntity
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** The rules the database itself enforces (constraints and triggers in the migrations). */
@QuarkusTest
class SchemaRulesTest {
    private fun failureMessage(block: () -> Unit): String {
        val error = assertThrows<Exception> { QuarkusTransaction.requiringNew().run(block) }

        // Deferred checks fail at commit; the database error then arrives as a suppressed exception.
        fun messages(t: Throwable): Sequence<String> =
            sequenceOf(t.message.orEmpty()) + t.suppressed.asSequence().flatMap(::messages) + (t.cause?.let(::messages) ?: emptySequence())
        return messages(error).joinToString(" | ")
    }

    @Test
    fun `a space cannot be moved below its own descendant`() {
        val media = Fixtures.space()
        val streaming = Fixtures.space(parentId = media)

        val message = failureMessage { SpaceEntity.findById(media)!!.also { it.parentId = streaming }.persistAndFlush() }

        assertTrue("ck_space_no_cycle" in message || "cannot be moved below" in message, message)
    }

    @Test
    fun `there is exactly one global space and every other space has a parent`() {
        val second =
            failureMessage {
                SpaceEntity()
                    .also {
                        it.kind = SpaceKind.GLOBAL
                        it.name = "Tweede globaal"
                    }.persistAndFlush()
            }
        assertTrue("uq_space_single_global" in second, second)

        val orphan = failureMessage { SpaceEntity().also { it.name = "Wees" }.persistAndFlush() }
        assertTrue("ck_space_parent" in orphan, orphan)
    }

    @Test
    fun `the global space cannot be archived or deleted`() {
        val archived =
            failureMessage {
                SpaceEntity
                    .findById(
                        WellKnownIds.GLOBAL_SPACE.toJava(),
                    )!!
                    .also { it.archivedAt = java.time.Instant.now() }
                    .persistAndFlush()
            }
        assertTrue("ck_space_global_not_archived" in archived, archived)

        val deleted = failureMessage { SpaceEntity.findById(WellKnownIds.GLOBAL_SPACE.toJava())!!.delete().also { SpaceEntity.flush() } }
        assertTrue("ck_space_global_not_deleted" in deleted || "cannot be deleted" in deleted, deleted)
    }

    @Test
    fun `subtasks move along when their parent moves to another list`() {
        val space = Fixtures.space()
        val from = Fixtures.list(space)
        val to = Fixtures.list(space)
        val parent = Fixtures.task(from)
        val child = Fixtures.task(from, parentTaskId = parent)
        val grandchild = Fixtures.task(from, parentTaskId = child)

        QuarkusTransaction.requiringNew().run { TaskEntity.findById(parent)!!.listId = to }

        QuarkusTransaction.requiringNew().run {
            assertEquals(to, TaskEntity.findById(child)!!.listId)
            assertEquals(to, TaskEntity.findById(grandchild)!!.listId)
        }
    }

    @Test
    fun `a subtask cannot be in another list than its parent`() {
        val space = Fixtures.space()
        val parent = Fixtures.task(Fixtures.list(space))
        val otherList = Fixtures.list(space)

        val message = failureMessage { Fixtures.task(otherList, parentTaskId = parent) }

        assertTrue("fk_task_parent" in message, message)
    }

    @Test
    fun `a task's stage must belong to the workflow of its list`() {
        val foreignStage =
            QuarkusTransaction.requiringNew().call {
                val workflow =
                    WorkflowEntity()
                        .also {
                            it.ownerSpaceId = WellKnownIds.GLOBAL_SPACE.toJava()
                            it.name = "Reparatie ${java.util.UUID.randomUUID()}"
                        }.also { it.persist() }
                StageEntity()
                    .also {
                        it.workflowId = workflow.id
                        it.name = "Gemeld"
                        it.category = StageCategory.NOT_STARTED
                    }.also { it.persist() }
                    .id
            }
        val list = Fixtures.list(Fixtures.space())

        val message = failureMessage { Fixtures.task(list, stageId = foreignStage) }

        assertTrue("ck_task_stage_in_workflow" in message || "does not belong to the workflow" in message, message)
    }
}
