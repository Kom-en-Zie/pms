package nl.komenzie.pms.list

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
import nl.komenzie.pms.activity.ActivityService
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.link.ExternalLinkService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.link.CreateExternalLinkRequest
import nl.komenzie.pms.shared.link.ExternalLinkDto
import nl.komenzie.pms.shared.list.ChangeWorkflowRequest
import nl.komenzie.pms.shared.list.MoveTaskListRequest
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.UpdateTaskListRequest
import nl.komenzie.pms.shared.property.EffectiveProperty
import nl.komenzie.pms.shared.property.UpdateListPropertyRequest
import nl.komenzie.pms.shared.task.CreateTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.view.CreateSavedViewRequest
import nl.komenzie.pms.shared.view.SavedViewDto
import nl.komenzie.pms.space.Guards
import nl.komenzie.pms.task.TaskService
import nl.komenzie.pms.view.SavedViewService
import nl.komenzie.pms.view.ViewScope
import java.util.UUID

/** Sections and projects, and the tasks in them. */
@Path(ApiPaths.LISTS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class TaskListResource(
    private val lists: TaskListService,
    private val listProperties: TaskListPropertyService,
    private val listWorkflows: TaskListWorkflowService,
    private val tasks: TaskService,
    private val views: SavedViewService,
    private val links: ExternalLinkService,
    private val activity: ActivityService,
    private val guards: Guards,
    private val currentUser: CurrentUser,
) {
    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): TaskListDto = lists.get(id, currentUser.caller())

    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateTaskListRequest,
    ): TaskListDto = lists.update(id, request, currentUser.caller())

    /** Deletes the list with all its tasks. Requires MANAGE on the space. */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = lists.delete(id, currentUser.caller())

    @POST
    @Path("{id}/move")
    fun move(
        @PathParam("id") id: UUID,
        request: MoveTaskListRequest,
    ): TaskListDto = lists.move(id, request, currentUser.caller())

    @PUT
    @Path("{id}/workflow")
    fun changeWorkflow(
        @PathParam("id") id: UUID,
        request: ChangeWorkflowRequest,
    ): TaskListDto = listWorkflows.changeWorkflow(id, request, currentUser.caller())

    /** The properties this list shows, in order, with whether they are required. */
    @GET
    @Path("{id}/properties")
    fun properties(
        @PathParam("id") id: UUID,
    ): List<EffectiveProperty> = listProperties.effectiveProperties(id, currentUser.caller())

    @PUT
    @Path("{id}/properties/{propertyId}")
    fun setProperty(
        @PathParam("id") id: UUID,
        @PathParam("propertyId") propertyId: UUID,
        request: UpdateListPropertyRequest,
    ): TaskListDto = listProperties.setProperty(id, propertyId, request, currentUser.caller())

    @DELETE
    @Path("{id}/properties/{propertyId}")
    fun resetProperty(
        @PathParam("id") id: UUID,
        @PathParam("propertyId") propertyId: UUID,
    ): TaskListDto = listProperties.resetProperty(id, propertyId, currentUser.caller())

    /** All tasks, subtasks included. */
    @GET
    @Path("{id}/tasks")
    fun tasks(
        @PathParam("id") id: UUID,
        @QueryParam("includeArchived") @DefaultValue("false") includeArchived: Boolean,
    ): List<TaskDto> = tasks.inList(id, currentUser.caller(), includeArchived)

    @POST
    @Path("{id}/tasks")
    fun createTask(
        @PathParam("id") id: UUID,
        request: CreateTaskRequest,
    ): Response = created(tasks.create(id, request, currentUser.caller()))

    @GET
    @Path("{id}/views")
    fun views(
        @PathParam("id") id: UUID,
    ): List<SavedViewDto> = views.list(ViewScope.List(id), currentUser.caller())

    @POST
    @Path("{id}/views")
    fun createView(
        @PathParam("id") id: UUID,
        request: CreateSavedViewRequest,
    ): Response = created(views.create(ViewScope.List(id), request, currentUser.caller()))

    @GET
    @Path("{id}/links")
    fun links(
        @PathParam("id") id: UUID,
    ): List<ExternalLinkDto> = links.list(ExternalLinkService.Owner(listId = id), currentUser.caller())

    @POST
    @Path("{id}/links")
    fun createLink(
        @PathParam("id") id: UUID,
        request: CreateExternalLinkRequest,
    ): Response = created(links.create(ExternalLinkService.Owner(listId = id), request, currentUser.caller()))

    @GET
    @Path("{id}/activity")
    fun activity(
        @PathParam("id") id: UUID,
        @QueryParam("before") before: UUID?,
        @QueryParam("limit") @DefaultValue("50") limit: Int,
    ): List<ActivityDto> {
        guards.list(id, currentUser.caller(), PermissionLevel.VIEW)
        return activity.list("listId", id, before, limit)
    }
}
