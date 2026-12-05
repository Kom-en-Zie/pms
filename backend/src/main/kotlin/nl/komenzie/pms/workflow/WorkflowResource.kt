package nl.komenzie.pms.workflow

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.MoveRequest
import nl.komenzie.pms.shared.workflow.CreateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateWorkflowRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import java.util.UUID

/** Workflows and their stages. Changes need MANAGE on the space that owns the workflow. */
@Path(ApiPaths.WORKFLOWS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class WorkflowResource(
    private val workflows: WorkflowService,
    private val stages: StageService,
    private val currentUser: CurrentUser,
) {
    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): WorkflowDto = workflows.get(id, currentUser.caller())

    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateWorkflowRequest,
    ): WorkflowDto = workflows.update(id, request, currentUser.caller())

    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = workflows.delete(id, currentUser.caller())

    @POST
    @Path("{id}/stages")
    fun addStage(
        @PathParam("id") id: UUID,
        request: CreateStageRequest,
    ): Response = created(stages.addStage(id, request, currentUser.caller()))

    @PATCH
    @Path("{id}/stages/{stageId}")
    fun updateStage(
        @PathParam("id") id: UUID,
        @PathParam("stageId") stageId: UUID,
        request: UpdateStageRequest,
    ): WorkflowDto = stages.updateStage(id, stageId, request, currentUser.caller())

    @POST
    @Path("{id}/stages/{stageId}/move")
    fun moveStage(
        @PathParam("id") id: UUID,
        @PathParam("stageId") stageId: UUID,
        request: MoveRequest,
    ): WorkflowDto = stages.moveStage(id, stageId, request.placement, currentUser.caller())

    /** Tasks in the stage move to `moveTasksTo` (required when the stage is in use). */
    @DELETE
    @Path("{id}/stages/{stageId}")
    fun deleteStage(
        @PathParam("id") id: UUID,
        @PathParam("stageId") stageId: UUID,
        @QueryParam("moveTasksTo") moveTasksTo: UUID?,
    ): WorkflowDto = stages.deleteStage(id, stageId, moveTasksTo, currentUser.caller())
}
