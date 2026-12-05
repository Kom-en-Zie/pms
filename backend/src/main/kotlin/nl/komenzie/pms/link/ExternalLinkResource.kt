package nl.komenzie.pms.link

import io.quarkus.security.Authenticated
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import java.util.UUID

@Path(ApiPaths.LINKS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
class ExternalLinkResource(
    private val links: ExternalLinkService,
    private val currentUser: CurrentUser,
) {
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = links.delete(id, currentUser.caller())
}
