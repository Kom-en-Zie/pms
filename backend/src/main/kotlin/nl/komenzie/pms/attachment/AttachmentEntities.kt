package nl.komenzie.pms.attachment

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.attachment.AttachmentSource
import nl.komenzie.pms.shared.attachment.AttachmentUsage
import java.time.Instant
import java.util.UUID

enum class StorageBackend { LOCAL, S3 }

@Entity
@Table(name = "attachment")
class AttachmentEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<AttachmentEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var spaceId: UUID
    lateinit var fileName: String
    lateinit var contentType: String
    var sizeBytes: Long = 0
    lateinit var checksumSha256: String

    @Enumerated(EnumType.STRING)
    var storageBackend: StorageBackend = StorageBackend.LOCAL
    lateinit var storageKey: String
    var imageWidth: Int? = null
    var imageHeight: Int? = null
    var uploadedBy: UUID? = null
    var createdAt: Instant = Instant.now()
    var deletedAt: Instant? = null
    var deletedBy: UUID? = null
}

/** One place where a task uses an attachment. Maintained by [TaskAttachmentIndexer]. */
@Entity
@Table(name = "task_attachment")
class TaskAttachmentEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<TaskAttachmentEntity, UUID> {
        fun ofTask(taskId: UUID): List<TaskAttachmentEntity> = list("taskId", taskId)
    }

    @Id
    var id: UUID = newId()
    lateinit var taskId: UUID
    lateinit var attachmentId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var source: AttachmentSource
    var commentId: UUID? = null
    var propertyId: UUID? = null
    var createdAt: Instant = Instant.now()

    fun usage() = AttachmentUsage(source, commentId?.toShared(), propertyId?.toShared())
}
