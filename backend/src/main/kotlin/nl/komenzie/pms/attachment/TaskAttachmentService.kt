package nl.komenzie.pms.attachment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.space.Guards
import org.jboss.resteasy.reactive.multipart.FileUpload
import java.util.UUID

/** The attachments section of a task: every file the task uses, wherever it is referenced. */
@ApplicationScoped
class TaskAttachmentService(
    private val guards: Guards,
    private val indexer: TaskAttachmentIndexer,
    private val changes: ChangePublisher,
    private val db: Db,
    private val attachments: AttachmentService,
) {
    /** Every file the task uses, with where it is used. */
    @Transactional
    fun ofTask(
        taskId: UUID,
        caller: Caller,
    ): List<TaskAttachmentDto> {
        guards.task(taskId, caller, PermissionLevel.VIEW)
        val rows = TaskAttachmentEntity.ofTask(taskId)
        if (rows.isEmpty()) return emptyList()
        val files = AttachmentEntity.list("id in ?1 and deletedAt is null", rows.map { it.attachmentId }.toSet()).associateBy { it.id }
        return rows
            .groupBy { it.attachmentId }
            .mapNotNull { (attachmentId, usages) ->
                files[attachmentId]?.let { TaskAttachmentDto(it.toDto(), usages.map { u -> u.usage() }) }
            }.sortedBy { it.attachment.createdAt }
    }

    /** Uploads a file straight into the task's attachments section. Requires EDIT. */
    @Transactional
    fun uploadToTask(
        taskId: UUID,
        file: FileUpload?,
        caller: Caller,
    ): AttachmentDto {
        val context = guards.task(taskId, caller, PermissionLevel.EDIT)
        val attachment = attachments.store(context.spaceId, file, caller)
        indexer.addUpload(taskId, attachment.id)
        db.flush()
        changes.publish(EntityType.TASK, taskId, ChangeOperation.UPDATED, context.spaceId, caller.userId)
        return attachment.toDto()
    }

    /** Removes a direct upload from the task (references in text stay; edit the text to remove those). */
    @Transactional
    fun removeFromTask(
        taskId: UUID,
        attachmentId: UUID,
        caller: Caller,
    ) {
        val context = guards.task(taskId, caller, PermissionLevel.EDIT)
        val removed =
            TaskAttachmentEntity.delete(
                "taskId = ?1 and attachmentId = ?2 and source = ?3",
                taskId,
                attachmentId,
                nl.komenzie.pms.shared.attachment.AttachmentSource.UPLOAD,
            )
        if (removed == 0L) throw NotFoundProblem("attachment.not_found")
        db.flush()
        changes.publish(EntityType.TASK, taskId, ChangeOperation.UPDATED, context.spaceId, caller.userId)
    }
}
