package nl.komenzie.pms.space

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.GET
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto

@Path(ApiPaths.SPACES)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
class SpaceResource(
    private val spaces: SpaceService,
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
    @Consumes(MediaType.APPLICATION_JSON)
    fun create(request: CreateSpaceRequest): Response =
        Response.status(Response.Status.CREATED).entity(spaces.create(request, currentUser.session)).build()
}
