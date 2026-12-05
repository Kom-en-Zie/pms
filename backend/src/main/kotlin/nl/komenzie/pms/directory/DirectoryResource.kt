package nl.komenzie.pms.directory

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
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.directory.CreateGroupRequest
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.directory.UpdateGroupRequest
import nl.komenzie.pms.shared.user.UserDto
import java.util.UUID

@Path(ApiPaths.DIRECTORY)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class DirectoryResource(
    private val directory: DirectoryService,
    private val currentUser: CurrentUser,
) {
    /** Groups that access can be granted to (Planning Center teams, positions, ... and custom groups). */
    @GET
    @Path("groups")
    fun groups(
        @QueryParam("kind") kind: DirectoryGroupKind?,
        @QueryParam("q") query: String?,
        @QueryParam("includeArchived") @DefaultValue("false") includeArchived: Boolean,
    ): List<DirectoryGroupDto> = directory.groups(kind, query, includeArchived)

    @POST
    @Path("groups")
    fun create(request: CreateGroupRequest): Response = created(directory.create(request, currentUser.caller()))

    @PATCH
    @Path("groups/{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateGroupRequest,
    ): DirectoryGroupDto = directory.update(id, request, currentUser.caller())

    @DELETE
    @Path("groups/{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = directory.delete(id, currentUser.caller())

    @GET
    @Path("groups/{id}/members")
    fun members(
        @PathParam("id") id: UUID,
    ): List<UserDto> = directory.members(id)

    @PUT
    @Path("groups/{id}/members/{userId}")
    fun addMember(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ) = directory.setMember(id, userId, true, currentUser.caller())

    @DELETE
    @Path("groups/{id}/members/{userId}")
    fun removeMember(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ) = directory.setMember(id, userId, false, currentUser.caller())
}
