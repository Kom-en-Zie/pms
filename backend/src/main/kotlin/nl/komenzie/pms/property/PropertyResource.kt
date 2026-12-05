package nl.komenzie.pms.property

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.MoveRequest
import nl.komenzie.pms.shared.property.CreateOptionRequest
import nl.komenzie.pms.shared.property.PropertyDefinitionDto
import nl.komenzie.pms.shared.property.UpdateOptionRequest
import nl.komenzie.pms.shared.property.UpdatePropertyRequest
import java.util.UUID

/** Property definitions and their options. Changes need MANAGE on the owner space. */
@Path(ApiPaths.PROPERTIES)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class PropertyResource(
    private val properties: PropertyService,
    private val options: PropertyOptionService,
    private val currentUser: CurrentUser,
) {
    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): PropertyDefinitionDto = properties.get(id, currentUser.caller())

    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdatePropertyRequest,
    ): PropertyDefinitionDto = properties.update(id, request, currentUser.caller())

    /** Deletes the property with all its values. Archive it to keep the values. */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = properties.delete(id, currentUser.caller())

    @POST
    @Path("{id}/move")
    fun move(
        @PathParam("id") id: UUID,
        request: MoveRequest,
    ): PropertyDefinitionDto = properties.move(id, request.placement, currentUser.caller())

    @POST
    @Path("{id}/options")
    fun addOption(
        @PathParam("id") id: UUID,
        request: CreateOptionRequest,
    ): Response = created(options.addOption(id, request, currentUser.caller()))

    @PATCH
    @Path("{id}/options/{optionId}")
    fun updateOption(
        @PathParam("id") id: UUID,
        @PathParam("optionId") optionId: UUID,
        request: UpdateOptionRequest,
    ): PropertyDefinitionDto = options.updateOption(id, optionId, request, currentUser.caller())

    @POST
    @Path("{id}/options/{optionId}/move")
    fun moveOption(
        @PathParam("id") id: UUID,
        @PathParam("optionId") optionId: UUID,
        request: MoveRequest,
    ): PropertyDefinitionDto = options.moveOption(id, optionId, request.placement, currentUser.caller())

    /** Deletes the option and removes it from all tasks. Archive it to keep existing values. */
    @DELETE
    @Path("{id}/options/{optionId}")
    fun deleteOption(
        @PathParam("id") id: UUID,
        @PathParam("optionId") optionId: UUID,
    ): PropertyDefinitionDto = options.deleteOption(id, optionId, currentUser.caller())
}
