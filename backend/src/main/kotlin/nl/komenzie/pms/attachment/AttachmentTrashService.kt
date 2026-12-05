package nl.komenzie.pms.attachment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Event
import jakarta.transaction.Transactional
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJsonText
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.list.TaskListEntity
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.live.Housekeeping
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityTypes
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.DeletedAttachmentDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPropertyValueEntity
import nl.komenzie.pms.task.TaskPropertyValueId
import java.time.Instant
import java.util.UUID

/** Deleting files: hidden first (restorable for 30 days), then purged for good. */
@ApplicationScoped
class AttachmentTrashService(
    private val guards: Guards,
    private val activity: ActivityService,
    private val purged: Event<AttachmentPurged>,
    private val changes: ChangePublisher,
    private val db: Db,
    private val attachments: AttachmentService,
) {
    /**
     * Removes a file everywhere it is used. The uploader (with EDIT) or someone with MANAGE may do
     * this. The bytes are purged by housekeeping later.
     */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val attachment = attachments.load(id, caller)
        requireUploaderOrManager(attachment, caller, "Only the uploader or a manager can delete this file")
        // Hidden, not removed: the places it is used stay recorded, so a restore puts it back.
        attachment.deletedAt = Instant.now()
        attachment.deletedBy = caller.userId
        db.flush()
        changes.publish(EntityType.ATTACHMENT, id, ChangeOperation.DELETED, attachment.spaceId, caller.userId)
        publishTasksUsing(id, caller)
    }

    /**
     * Brings a deleted file back, everywhere it was used, until housekeeping purges it
     * ([Housekeeping.DELETED_ATTACHMENT_RETENTION]). The uploader (with EDIT) or someone with
     * MANAGE may do this. Restoring a file that isn't deleted does nothing.
     */
    @Transactional
    fun restore(
        id: UUID,
        caller: Caller,
    ): AttachmentDto {
        val attachment = AttachmentEntity.findById(id) ?: throw NotFoundProblem("attachment.not_found")
        guards.space(attachment.spaceId, caller, PermissionLevel.VIEW)
        if (attachment.deletedAt == null) return attachment.toDto()
        requireUploaderOrManager(attachment, caller, "Only the uploader or a manager can restore this file")
        attachment.deletedAt = null
        attachment.deletedBy = null
        db.flush()
        changes.publish(
            EntityType.ATTACHMENT,
            id,
            ChangeOperation.CREATED,
            attachment.spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(AttachmentDto.serializer(), attachment.toDto()),
        )
        publishTasksUsing(id, caller)
        return attachment.toDto()
    }

    /**
     * Deleted files of a space that can still be restored, newest first. Managers see all of
     * them; others with EDIT see the ones they uploaded.
     */
    @Transactional
    fun deletedInSpace(
        spaceId: UUID,
        caller: Caller,
    ): List<DeletedAttachmentDto> {
        guards.space(spaceId, caller, PermissionLevel.EDIT)
        val manager = guards.level(spaceId, caller)?.includes(PermissionLevel.MANAGE) == true
        return AttachmentEntity
            .list("spaceId = ?1 and deletedAt is not null order by deletedAt desc", spaceId)
            .filter { manager || it.uploadedBy == caller.userId }
            .map {
                DeletedAttachmentDto(
                    attachment = it.toDto(),
                    deletedAt = it.deletedAt!!.toShared(),
                    deletedBy = it.deletedBy?.toShared(),
                    purgeAfter = it.deletedAt!!.plus(Housekeeping.DELETED_ATTACHMENT_RETENTION).toShared(),
                )
            }
    }

    /**
     * Removes a file for good, right away, whether it is in use or already deleted. For files
     * that must not stay around (e.g. personal data uploaded by mistake). The uploader (with EDIT)
     * or someone with MANAGE may do this. There is no undo.
     */
    @Transactional
    fun deletePermanently(
        id: UUID,
        caller: Caller,
    ) {
        val attachment = AttachmentEntity.findById(id) ?: throw NotFoundProblem("attachment.not_found")
        guards.space(attachment.spaceId, caller, PermissionLevel.VIEW)
        requireUploaderOrManager(attachment, caller, "Only the uploader or a manager can delete this file permanently")
        val tasks = tasksUsing(id)
        purge(attachment)
        activity.record(
            ActivityTypes.ATTACHMENT_PURGED,
            caller.userId,
            attachment.spaceId,
            data = buildJsonObject { put("attachmentId", id.toString()) },
        )
        changes.publish(EntityType.ATTACHMENT, id, ChangeOperation.DELETED, attachment.spaceId, caller.userId)
        publishTasks(tasks, caller.userId)
    }

    /** Purges files deleted before [deletedBefore] (housekeeping). Returns how many. */
    @Transactional(Transactional.TxType.MANDATORY)
    fun purgeDeletedBefore(deletedBefore: Instant): Int {
        val expired = AttachmentEntity.list("deletedAt < ?1", deletedBefore)
        expired.forEach(::purge)
        return expired.size
    }

    /**
     * Removes the row (and with it every `task_attachment` row) and the file's id from ATTACHMENTS
     * property values. The bytes are deleted after commit ([LocalAttachmentStorage.onPurged]), so a
     * rolled-back purge never leaves a row without its file.
     */
    private fun purge(attachment: AttachmentEntity) {
        val shared = attachment.id.toShared()

        @Suppress("UNCHECKED_CAST")
        val rows =
            db.em
                .createNativeQuery(
                    "select cast(task_id as text), cast(property_id as text) from task_property_value " +
                        "where value ->> 'type' = 'ATTACHMENTS' and value -> 'attachmentIds' @> jsonb_build_array(cast(?1 as text))",
                ).setParameter(1, attachment.id.toString())
                .resultList as List<Array<Any>>
        for ((taskId, propertyId) in rows) {
            val row =
                TaskPropertyValueEntity.findById(
                    TaskPropertyValueId(UUID.fromString(taskId as String), UUID.fromString(propertyId as String)),
                )
                    ?: continue
            val value = PmsJson.decodeFromString(PropertyValue.serializer(), row.value) as? PropertyValue.Attachments ?: continue
            val remaining = value.attachmentIds - shared
            if (remaining.isEmpty()) {
                row.delete()
            } else {
                row.value =
                    PropertyValue.serializer().toJsonText(PropertyValue.Attachments(remaining))
            }
        }
        val key = attachment.storageKey
        attachment.delete()
        db.flush()
        purged.fire(AttachmentPurged(key))
    }

    private fun requireUploaderOrManager(
        attachment: AttachmentEntity,
        caller: Caller,
        message: String,
    ) {
        val level = guards.level(attachment.spaceId, caller)
        val allowed =
            (attachment.uploadedBy == caller.userId && level?.includes(PermissionLevel.EDIT) == true) ||
                level?.includes(PermissionLevel.MANAGE) == true
        if (!allowed) throw ForbiddenProblem("attachment.not_uploader", message)
    }

    /** Tasks that show the file in their attachments section need to refresh. */
    private fun publishTasksUsing(
        attachmentId: UUID,
        caller: Caller,
    ) = publishTasks(tasksUsing(attachmentId), caller.userId)

    private fun tasksUsing(attachmentId: UUID): List<UUID> =
        TaskAttachmentEntity
            .list("attachmentId", attachmentId)
            .map {
                it.taskId
            }.distinct()

    private fun publishTasks(
        taskIds: List<UUID>,
        actorId: UUID,
    ) {
        taskIds.forEach { taskId ->
            TaskEntity.findById(taskId)?.let {
                changes.publish(EntityType.TASK, taskId, ChangeOperation.UPDATED, TaskListEntity.findById(it.listId)!!.spaceId, actorId)
            }
        }
    }
}
