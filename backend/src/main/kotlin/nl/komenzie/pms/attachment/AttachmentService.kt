package nl.komenzie.pms.attachment

import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Event
import jakarta.transaction.Transactional
import jakarta.ws.rs.core.Response
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ProblemException
import nl.komenzie.pms.common.error.ValidationProblem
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
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPropertyValueEntity
import nl.komenzie.pms.task.TaskPropertyValueId
import org.jboss.resteasy.reactive.multipart.FileUpload
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import javax.imageio.ImageIO

/** What a download needs. */
class AttachmentDownload(
    val path: Path,
    val fileName: String,
    val contentType: String,
    val size: Long,
    val sha256: String,
)

@ApplicationScoped
class AttachmentService(
    private val guards: Guards,
    private val storage: LocalAttachmentStorage,
    private val config: AttachmentConfig,
    private val indexer: TaskAttachmentIndexer,
    private val activity: ActivityService,
    private val purged: Event<AttachmentPurged>,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Uploads a file into a space (e.g. for a space or list description). Requires EDIT. */
    @Transactional
    fun upload(
        spaceId: UUID,
        file: FileUpload?,
        caller: Caller,
    ): AttachmentDto {
        guards.space(spaceId, caller, PermissionLevel.EDIT)
        return store(spaceId, file, caller).toDto()
    }

    @Transactional
    fun get(
        id: UUID,
        caller: Caller,
    ): AttachmentDto = load(id, caller).toDto()

    @Transactional
    fun download(
        id: UUID,
        caller: Caller,
    ): AttachmentDownload {
        val attachment = load(id, caller)
        return AttachmentDownload(
            storage.path(attachment.storageKey),
            attachment.fileName,
            attachment.contentType,
            attachment.sizeBytes,
            attachment.checksumSha256,
        )
    }

    /**
     * Removes a file everywhere it is used. The uploader (with EDIT) or someone with MANAGE may do
     * this. The bytes are purged by housekeeping later.
     */
    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val attachment = load(id, caller)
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

    // --- The attachments section of a task -----------------------------------------------------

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
        val attachment = store(context.spaceId, file, caller)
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

    private fun load(
        id: UUID,
        caller: Caller,
    ): AttachmentEntity {
        val attachment = AttachmentEntity.findById(id)?.takeIf { it.deletedAt == null } ?: throw NotFoundProblem("attachment.not_found")
        // Referencing a file never grants access: only the space it was uploaded in counts.
        guards.space(attachment.spaceId, caller, PermissionLevel.VIEW)
        return attachment
    }

    private fun store(
        spaceId: UUID,
        file: FileUpload?,
        caller: Caller,
    ): AttachmentEntity {
        if (file == null) throw ValidationProblem(listOf(ValidationError("file", ValidationError.REQUIRED)))
        if (file.size() > config.maxSize()) {
            throw ProblemException(
                Response.Status.REQUEST_ENTITY_TOO_LARGE,
                "attachment.too_large",
                "Files can be at most ${config.maxSize() / (1024 * 1024)} MB",
            )
        }
        val contentType = cleanContentType(file.contentType())
        val blob = storage.store(file.uploadedFile())
        val size = if (contentType.startsWith("image/")) imageSize(storage.path(blob.key)) else null
        val attachment =
            AttachmentEntity().also {
                it.spaceId = spaceId
                it.fileName = cleanFileName(file.fileName())
                it.contentType = contentType
                it.sizeBytes = blob.size
                it.checksumSha256 = blob.sha256
                it.storageBackend = StorageBackend.LOCAL
                it.storageKey = blob.key
                it.imageWidth = size?.first
                it.imageHeight = size?.second
                it.uploadedBy = caller.userId
            }
        attachment.persist()
        db.flush()
        changes.publish(
            EntityType.ATTACHMENT,
            attachment.id,
            ChangeOperation.CREATED,
            spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(AttachmentDto.serializer(), attachment.toDto()),
        )
        return attachment
    }

    companion object {
        private val MEDIA_TYPE = Regex("^[a-z0-9][a-z0-9!#$&^_.+-]*/[a-z0-9][a-z0-9!#$&^_.+-]*$")

        fun cleanContentType(raw: String?): String =
            raw
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                ?.takeIf { MEDIA_TYPE.matches(it) } ?: "application/octet-stream"

        fun cleanFileName(raw: String?): String =
            raw
                ?.substringAfterLast('/')
                ?.substringAfterLast('\\')
                ?.filter { !it.isISOControl() }
                ?.trim()
                ?.take(255)
                ?.takeIf { it.isNotEmpty() && it != "." && it != ".." }
                ?: "bestand"

        private fun imageSize(path: Path): Pair<Int, Int>? =
            runCatching {
                ImageIO.createImageInputStream(path.toFile()).use { input ->
                    val readers = ImageIO.getImageReaders(input)
                    if (!readers.hasNext()) return@use null
                    val reader = readers.next()
                    try {
                        reader.input = input
                        reader.getWidth(0) to reader.getHeight(0)
                    } finally {
                        reader.dispose()
                    }
                }
            }.getOrNull()
    }
}

fun AttachmentEntity.toDto() =
    AttachmentDto(
        id = id.toShared(),
        fileName = fileName,
        contentType = contentType,
        sizeBytes = sizeBytes,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        uploadedBy = uploadedBy?.toShared(),
        createdAt = createdAt.toShared(),
    )
