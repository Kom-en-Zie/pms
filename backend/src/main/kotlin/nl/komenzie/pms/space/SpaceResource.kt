package nl.komenzie.pms.space

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.PUT
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.attachment.AttachmentService
import nl.komenzie.pms.attachment.AttachmentTrashService
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.list.TaskListService
import nl.komenzie.pms.property.PropertyService
import nl.komenzie.pms.shared.access.CreateGrantRequest
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.SpaceAccessDto
import nl.komenzie.pms.shared.access.SpaceGrantDto
import nl.komenzie.pms.shared.access.UpdateGrantRequest
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.attachment.DeletedAttachmentDto
import nl.komenzie.pms.shared.list.CreateTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.property.CreatePropertyRequest
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.MoveSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceSettingsDto
import nl.komenzie.pms.shared.space.UpdateSpaceRequest
import nl.komenzie.pms.shared.view.CreateSavedViewRequest
import nl.komenzie.pms.shared.view.SavedViewDto
import nl.komenzie.pms.shared.workflow.CreateWorkflowRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import nl.komenzie.pms.view.SavedViewService
import nl.komenzie.pms.view.ViewScope
import nl.komenzie.pms.workflow.WorkflowService
import org.jboss.resteasy.reactive.RestForm
import org.jboss.resteasy.reactive.multipart.FileUpload
import java.util.UUID

/** Everything under /spaces. Sub-collections delegate to their feature's service. */
@Path(ApiPaths.SPACES)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class SpaceResource(
    private val spaces: SpaceService,
    private val settings: SpaceSettingsService,
    private val grants: SpaceGrantService,
    private val workflows: WorkflowService,
    private val properties: PropertyService,
    private val lists: TaskListService,
    private val views: SavedViewService,
    private val attachments: AttachmentService,
    private val attachmentTrash: AttachmentTrashService,
    private val activity: ActivityService,
    private val guards: Guards,
    private val currentUser: CurrentUser,
) {
    /**
     * Spaces the caller can see, each with their effective level. A space whose parent is not in
     * the result is shown as a top-level entry by the client.
     */
    @GET
    fun list(): List<SpaceDto> = spaces.visibleSpaces(currentUser.session)

    /** Create a sub-space. Requires MANAGE on the parent. */
    @POST
    fun create(request: CreateSpaceRequest): Response = created(spaces.create(request, currentUser.session))

    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): SpaceDto = spaces.get(id, currentUser.caller())

    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateSpaceRequest,
    ): SpaceDto = spaces.update(id, request, currentUser.caller())

    /** Deletes an empty space. Requires MANAGE on the parent. */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = spaces.delete(id, currentUser.caller())

    @POST
    @Path("{id}/move")
    fun move(
        @PathParam("id") id: UUID,
        request: MoveSpaceRequest,
    ): SpaceDto = spaces.move(id, request, currentUser.caller())

    // --- Settings ------------------------------------------------------------------------------

    @GET
    @Path("{id}/settings")
    fun settings(
        @PathParam("id") id: UUID,
    ): SpaceSettingsDto = settings.settings(id, currentUser.caller())

    @PUT
    @Path("{id}/settings/{key}")
    fun putSetting(
        @PathParam("id") id: UUID,
        @PathParam("key") key: String,
        value: JsonElement,
    ): SpaceSettingsDto = settings.putSetting(id, key, value, currentUser.caller())

    @DELETE
    @Path("{id}/settings/{key}")
    fun deleteSetting(
        @PathParam("id") id: UUID,
        @PathParam("key") key: String,
    ) = settings.deleteSetting(id, key, currentUser.caller())

    // --- Access --------------------------------------------------------------------------------

    @GET
    @Path("{id}/grants")
    fun grants(
        @PathParam("id") id: UUID,
    ): SpaceAccessDto = grants.grants(id, currentUser.caller())

    @POST
    @Path("{id}/grants")
    fun addGrant(
        @PathParam("id") id: UUID,
        request: CreateGrantRequest,
    ): Response = created(grants.addGrant(id, request, currentUser.caller()))

    @PATCH
    @Path("{id}/grants/{grantId}")
    fun updateGrant(
        @PathParam("id") id: UUID,
        @PathParam("grantId") grantId: UUID,
        request: UpdateGrantRequest,
    ): SpaceGrantDto = grants.updateGrant(id, grantId, request, currentUser.caller())

    @DELETE
    @Path("{id}/grants/{grantId}")
    fun deleteGrant(
        @PathParam("id") id: UUID,
        @PathParam("grantId") grantId: UUID,
    ) = grants.deleteGrant(id, grantId, currentUser.caller())

    // --- Definitions ---------------------------------------------------------------------------

    /** Workflows usable in this space (its own and inherited ones). */
    @GET
    @Path("{id}/workflows")
    fun workflows(
        @PathParam("id") id: UUID,
        @QueryParam("includeArchived") @DefaultValue("false") includeArchived: Boolean,
    ): List<WorkflowDto> = workflows.available(id, currentUser.caller(), includeArchived)

    @POST
    @Path("{id}/workflows")
    fun createWorkflow(
        @PathParam("id") id: UUID,
        request: CreateWorkflowRequest,
    ): Response = created(workflows.create(id, request, currentUser.caller()))

    /** Properties usable in this space (its own and inherited ones). */
    @GET
    @Path("{id}/properties")
    fun properties(
        @PathParam("id") id: UUID,
        @QueryParam("includeArchived") @DefaultValue("false") includeArchived: Boolean,
    ): List<PropertyDefinitionDto> = properties.available(id, currentUser.caller(), includeArchived)

    @POST
    @Path("{id}/properties")
    fun createProperty(
        @PathParam("id") id: UUID,
        request: CreatePropertyRequest,
    ): Response = created(properties.create(id, request, currentUser.caller()))

    // --- Content -------------------------------------------------------------------------------

    @GET
    @Path("{id}/lists")
    fun lists(
        @PathParam("id") id: UUID,
        @QueryParam("includeArchived") @DefaultValue("false") includeArchived: Boolean,
        @QueryParam("includeTemplates") @DefaultValue("false") includeTemplates: Boolean,
    ): List<TaskListDto> = lists.inSpace(id, currentUser.caller(), includeArchived, includeTemplates)

    @POST
    @Path("{id}/lists")
    fun createList(
        @PathParam("id") id: UUID,
        request: CreateTaskListRequest,
    ): Response = created(lists.create(id, request, currentUser.caller()))

    @GET
    @Path("{id}/views")
    fun views(
        @PathParam("id") id: UUID,
    ): List<SavedViewDto> = views.list(ViewScope.Space(id), currentUser.caller())

    @POST
    @Path("{id}/views")
    fun createView(
        @PathParam("id") id: UUID,
        request: CreateSavedViewRequest,
    ): Response = created(views.create(ViewScope.Space(id), request, currentUser.caller()))

    /** Upload a file into the space (multipart field `file`), e.g. for a description. */
    @POST
    @Path("{id}/attachments")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    fun upload(
        @PathParam("id") id: UUID,
        @RestForm("file") file: FileUpload?,
    ): Response = created(attachments.upload(id, file, currentUser.caller()))

    /** Deleted files that can still be restored (managers: all; others with EDIT: their own). */
    @GET
    @Path("{id}/attachments/deleted")
    fun deletedAttachments(
        @PathParam("id") id: UUID,
    ): List<DeletedAttachmentDto> = attachmentTrash.deletedInSpace(id, currentUser.caller())

    @GET
    @Path("{id}/activity")
    fun activity(
        @PathParam("id") id: UUID,
        @QueryParam("before") before: UUID?,
        @QueryParam("limit") @DefaultValue("50") limit: Int,
    ): List<ActivityDto> {
        guards.space(id, currentUser.caller(), PermissionLevel.VIEW)
        return activity.list("spaceId", id, before, limit)
    }
}
