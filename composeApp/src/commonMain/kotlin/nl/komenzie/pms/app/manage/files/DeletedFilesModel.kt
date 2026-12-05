package nl.komenzie.pms.app.manage.files

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.attachment.DeletedAttachmentDto
import nl.komenzie.pms.shared.live.EntityType
import kotlin.uuid.Uuid

/** Files deleted in a space, which can be restored until they are purged. */
internal class DeletedFilesModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val deleted = Resource(graph, scope, "deleted:$id") { api.get<List<DeletedAttachmentDto>>(ApiPaths.spaceDeletedAttachments(id)) }

    init {
        scope.launch { graph.changes(EntityType.ATTACHMENT) { it.spaceId == id }.collect { deleted.refresh() } }
    }

    fun restore(file: DeletedAttachmentDto) {
        deleted.update { all -> all.filter { it.attachment.id != file.attachment.id } }
        graph.launchAttempt { api.post<Unit?, AttachmentDto>(ApiPaths.attachmentRestore(file.attachment.id), null) }
    }

    fun purge(file: DeletedAttachmentDto) {
        deleted.update { all -> all.filter { it.attachment.id != file.attachment.id } }
        graph.launchAttempt { api.call("DELETE", ApiPaths.attachmentPermanently(file.attachment.id)) }
    }
}
