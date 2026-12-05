package nl.komenzie.pms.task

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.attachment.TaskAttachmentIndexer
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.property.PropertyValueChecker
import nl.komenzie.pms.shared.workflow.StageMapping
import nl.komenzie.pms.workflow.StageEntity
import nl.komenzie.pms.workflow.WorkflowEntity
import nl.komenzie.pms.workflow.WorkflowService
import java.util.UUID

/** Copies the tasks of a list into another one, for project templates. */
@ApplicationScoped
class TaskCopier(
    private val values: PropertyValueChecker,
    private val indexer: TaskAttachmentIndexer,
    private val db: Db,
) {
    /**
     * Copies a task tree into another list (project templates). Stages map by category; values are
     * copied for properties usable in the target space. Returns the number of copied tasks.
     */
    @Transactional(Transactional.TxType.MANDATORY)
    fun copyTasks(
        source: TaskListEntity,
        target: TaskListEntity,
        caller: Caller,
    ): Int {
        val tasks = TaskEntity.list("listId = ?1 and archivedAt is null", source.id)
        if (tasks.isEmpty()) return 0
        val targetStages = StageEntity.ofWorkflow(target.workflowId).filter { it.archivedAt == null }
        val stageMap =
            StageMapping
                .map(
                    StageEntity.ofWorkflow(source.workflowId).map { it.toDto() },
                    WorkflowEntity.findById(target.workflowId)!!.toDto(targetStages),
                ).mapKeys { it.key.toJava() }
                .mapValues { it.value.toJava() }
        val categories = targetStages.associate { it.id to it.category }
        val definitions = values.definitionsFor(target.spaceId)
        val valuesByTask = TaskPropertyValueEntity.list("id.taskId in ?1", tasks.map { it.id }).groupBy { it.id.taskId!! }
        val copies = HashMap<UUID, UUID>()
        // Parents before children.
        val byParent = tasks.groupBy { it.parentTaskId }
        val ordered = ArrayList<TaskEntity>()
        val queue = ArrayDeque(byParent[null].orEmpty())
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            ordered += next
            byParent[next.id]?.let(queue::addAll)
        }
        for (original in ordered) {
            val copy =
                TaskEntity().also {
                    it.listId = target.id
                    it.parentTaskId = original.parentTaskId?.let(copies::get)
                    it.stageId = stageMap.getValue(original.stageId)
                    it.title = original.title
                    it.description = original.description
                    it.priority = original.priority
                    it.position = original.position
                    it.recurrenceRule = original.recurrenceRule
                    it.createdBy = caller.userId
                    it.updatedBy = caller.userId
                    WorkflowService.applyCompletion(it, categories.getValue(it.stageId), caller.userId)
                }
            copy.persist()
            copies[original.id] = copy.id
            addWatcherRow(copy.id, caller.userId)
            valuesByTask[original.id].orEmpty().filter { it.id.propertyId in definitions }.forEach { value ->
                TaskPropertyValueEntity()
                    .also {
                        it.id = TaskPropertyValueId(copy.id, value.id.propertyId)
                        it.value = value.value
                        it.updatedBy = caller.userId
                    }.persist()
            }
            db.flush()
        }
        copies.values.forEach { indexer.reindex(it) }
        return copies.size
    }
}
