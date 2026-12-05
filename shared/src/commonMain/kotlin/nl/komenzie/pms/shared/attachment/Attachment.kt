package nl.komenzie.pms.shared.attachment

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.property.PropertyValue
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
data class AttachmentDto(
    val id: Uuid,
    val fileName: String,
    val contentType: String,
    val sizeBytes: Long,
    val imageWidth: Int? = null,
    val imageHeight: Int? = null,
    val uploadedBy: Uuid? = null,
    val createdAt: Instant,
)

/** Where a task uses an attachment. */
@Serializable
enum class AttachmentSource {
    /** Uploaded straight into the task's attachments section. */
    UPLOAD,

    /** Referenced from the task description. */
    DESCRIPTION,

    /** Referenced from a comment on the task. */
    COMMENT,

    /** Referenced from a property value (RICH_TEXT or ATTACHMENTS). */
    PROPERTY,
}

/** One place where a task uses an attachment (a `task_attachment` row). */
@Serializable
data class AttachmentUsage(
    val source: AttachmentSource,
    val commentId: Uuid? = null,
    val propertyId: Uuid? = null,
)

/** An entry of a task's attachments section: the file plus every place the task uses it. */
@Serializable
data class TaskAttachmentDto(
    val attachment: AttachmentDto,
    val usages: List<AttachmentUsage>,
)

/**
 * Attachment pointers in AsciiDoc.
 *
 * An attachment is referenced as `attachment:<uuid>`, used as the target of the standard AsciiDoc
 * macros, so the text stays valid AsciiDoc:
 *
 * ```asciidoc
 * image::attachment:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b[Kabelschema]
 * Zie link:attachment:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8c[offerte.pdf].
 * ```
 *
 * Renderers resolve the target to the attachment's download URL. Every reference counts, wherever
 * it appears in the text.
 */
object AttachmentReferences {
    const val SCHEME = "attachment:"

    private val REFERENCE =
        Regex("(^|[^A-Za-z0-9_-])attachment:([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})")

    fun extract(asciidoc: String): Set<Uuid> =
        REFERENCE
            .findAll(asciidoc)
            .map { Uuid.parse(it.groupValues[2].lowercase()) }
            .toCollection(LinkedHashSet())

    fun target(id: Uuid): String = "$SCHEME$id"

    fun imageMacro(
        id: Uuid,
        alt: String = "",
    ): String = "image::${target(id)}[$alt]"

    fun linkMacro(
        id: Uuid,
        label: String,
    ): String = "link:${target(id)}[$label]"
}

/** One reference found by [TaskAttachmentIndex], i.e. one `task_attachment` row. */
data class TaskAttachmentRef(
    val attachmentId: Uuid,
    val usage: AttachmentUsage,
)

/**
 * Computes a task's attachments section from everything in the task that can point at a file.
 * The backend stores the result in `task_attachment` whenever one of the inputs changes.
 */
object TaskAttachmentIndex {
    fun compute(
        uploads: Collection<Uuid>,
        description: String,
        comments: Map<Uuid, String>,
        properties: Map<Uuid, PropertyValue>,
    ): Set<TaskAttachmentRef> =
        buildSet {
            uploads.forEach { add(TaskAttachmentRef(it, AttachmentUsage(AttachmentSource.UPLOAD))) }
            AttachmentReferences.extract(description).forEach {
                add(TaskAttachmentRef(it, AttachmentUsage(AttachmentSource.DESCRIPTION)))
            }
            comments.forEach { (commentId, body) ->
                AttachmentReferences.extract(body).forEach {
                    add(TaskAttachmentRef(it, AttachmentUsage(AttachmentSource.COMMENT, commentId = commentId)))
                }
            }
            properties.forEach { (propertyId, value) ->
                value.referencedAttachmentIds().forEach {
                    add(TaskAttachmentRef(it, AttachmentUsage(AttachmentSource.PROPERTY, propertyId = propertyId)))
                }
            }
        }
}

/** A deleted file that can still be restored (`GET /spaces/{id}/attachments/deleted`). */
@Serializable
data class DeletedAttachmentDto(
    val attachment: AttachmentDto,
    val deletedAt: Instant,
    val deletedBy: Uuid? = null,
    /** After this moment the file is gone for good. */
    val purgeAfter: Instant,
)
