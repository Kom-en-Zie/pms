package nl.komenzie.pms.app.tasks

import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_undo
import nl.komenzie.pms.app.resources.attachment_deleted
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.property.PropertyValue
import org.jetbrains.compose.resources.getString
import kotlin.uuid.Uuid

/** The files of a task (wherever they are used in it), uploading and deleting them. */
class TaskFiles(
    private val model: TaskModel,
    scope: CoroutineScope,
) {
    private val graph = model.graph
    private val api = model.api

    val attachments =
        Resource(graph, scope, "attachments:${model.id}") { api.get<List<TaskAttachmentDto>>(ApiPaths.taskAttachments(model.id)) }

    /** Uploads in progress, shown as a progress bar where the files go. */
    val uploading = mutableIntStateOf(0)

    init {
        scope.launch {
            graph
                .changes(
                    EntityType.COMMENT,
                    EntityType.ATTACHMENT,
                ) { it.spaceId == model.spaceId }
                .collect { attachments.refresh() }
        }
    }

    private suspend fun <T> withUpload(block: suspend () -> T): T {
        uploading.intValue++
        try {
            return block()
        } finally {
            uploading.intValue--
        }
    }

    fun open(attachmentId: Uuid) = graph.platform.openInNewTab(api.contentUrl(attachmentId))

    /** Uploads into the attachments section. */
    fun upload() =
        graph.launchAttempt {
            val files = graph.platform.pickFiles()
            if (files.isEmpty()) return@launchAttempt
            withUpload { files.forEach { api.upload(ApiPaths.taskAttachments(model.id), it) } }
            attachments.refresh()
        }

    /** Uploads a file and returns the AsciiDoc that references it (for comments and descriptions). */
    suspend fun uploadForText(): String? {
        val file = graph.platform.pickFiles().firstOrNull() ?: return null
        val spaceId = model.spaceId ?: return null
        val uploaded = withUpload { api.upload(ApiPaths.spaceAttachments(spaceId), file) }
        return if (uploaded.contentType.startsWith("image/")) {
            "\n" + AttachmentReferences.imageMacro(uploaded.id, uploaded.fileName) + "\n"
        } else {
            AttachmentReferences.linkMacro(uploaded.id, uploaded.fileName)
        }
    }

    /** Uploads files for an ATTACHMENTS property. */
    fun uploadToProperty(
        propertyId: Uuid,
        current: List<Uuid>,
    ) = graph.launchAttempt {
        val spaceId = model.spaceId ?: return@launchAttempt
        val files = graph.platform.pickFiles()
        if (files.isEmpty()) return@launchAttempt
        val uploaded: List<AttachmentDto> = withUpload { files.map { api.upload(ApiPaths.spaceAttachments(spaceId), it) } }
        model.setProperty(propertyId, PropertyValue.Attachments(current + uploaded.map { it.id }))
    }

    /** Hides the file everywhere, with an undo that restores it. */
    fun delete(attachmentId: Uuid) {
        attachments.update { all -> all.filter { it.attachment.id != attachmentId } }
        graph.launchAttempt {
            api.call("DELETE", ApiPaths.attachment(attachmentId))
            graph.messages.show(getString(Res.string.attachment_deleted), getString(Res.string.action_undo)) {
                graph.launchAttempt {
                    api.post<Unit?, AttachmentDto>(ApiPaths.attachmentRestore(attachmentId), null)
                    attachments.refresh()
                }
            }
        }
    }

    fun deletePermanently(attachmentId: Uuid) {
        attachments.update { all -> all.filter { it.attachment.id != attachmentId } }
        graph.launchAttempt {
            try {
                api.call("DELETE", ApiPaths.attachmentPermanently(attachmentId))
            } finally {
                attachments.refresh()
            }
        }
    }
}
