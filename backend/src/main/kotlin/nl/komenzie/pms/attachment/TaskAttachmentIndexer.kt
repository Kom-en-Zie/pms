package nl.komenzie.pms.attachment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.comment.CommentEntity
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.attachment.AttachmentSource
import nl.komenzie.pms.shared.attachment.AttachmentUsage
import nl.komenzie.pms.shared.attachment.TaskAttachmentIndex
import nl.komenzie.pms.shared.attachment.TaskAttachmentRef
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPropertyValueEntity
import java.util.UUID

/**
 * Keeps a task's attachments section (`task_attachment`) in sync with everything in the task that
 * points at a file: direct uploads, the description, comments and property values.
 *
 * Call [reindex] in the same transaction as any change to those, so the section is never stale.
 */
@ApplicationScoped
class TaskAttachmentIndexer {
    @Transactional(Transactional.TxType.MANDATORY)
    fun reindex(taskId: UUID) {
        val task = TaskEntity.findById(taskId) ?: return
        val existing = TaskAttachmentEntity.ofTask(taskId)
        val comments = CommentEntity.ofTask(taskId).filter { it.deletedAt == null }.associate { it.id.toShared() to it.body }
        val properties =
            TaskPropertyValueEntity.ofTask(taskId).associate {
                it.id.propertyId!!.toShared() to PmsJson.decodeFromString(PropertyValue.serializer(), it.value)
            }
        val computed =
            TaskAttachmentIndex.compute(
                uploads = existing.filter { it.source == AttachmentSource.UPLOAD }.map { it.attachmentId.toShared() },
                description = task.description,
                comments = comments,
                properties = properties,
            )
        // References to files that don't exist (anymore) are ignored rather than failing the edit.
        // Deleted-but-restorable files keep their rows (hidden when reading), so a restore brings
        // them back everywhere they are used.
        val ids = computed.map { it.attachmentId.toJava() }.toSet()
        val existingFiles =
            if (ids.isEmpty()) emptySet() else AttachmentEntity.list("id in ?1", ids).mapTo(HashSet()) { it.id }
        val wanted = computed.filterTo(HashSet()) { it.attachmentId.toJava() in existingFiles }

        val current = existing.associateBy { TaskAttachmentRef(it.attachmentId.toShared(), it.usage()) }
        (current.keys - wanted).forEach { current.getValue(it).delete() }
        (wanted - current.keys).forEach { ref -> newRow(taskId, ref).persist() }
    }

    /** Adds a file straight to the task's attachments section. */
    @Transactional(Transactional.TxType.MANDATORY)
    fun addUpload(
        taskId: UUID,
        attachmentId: UUID,
    ) {
        val ref = TaskAttachmentRef(attachmentId.toShared(), AttachmentUsage(AttachmentSource.UPLOAD))
        if (TaskAttachmentEntity.ofTask(taskId).none { TaskAttachmentRef(it.attachmentId.toShared(), it.usage()) == ref }) {
            newRow(taskId, ref).persist()
        }
    }

    private fun newRow(
        taskId: UUID,
        ref: TaskAttachmentRef,
    ) = TaskAttachmentEntity().also {
        it.taskId = taskId
        it.attachmentId = ref.attachmentId.toJava()
        it.source = ref.usage.source
        it.commentId = ref.usage.commentId?.toJava()
        it.propertyId = ref.usage.propertyId?.toJava()
    }
}
