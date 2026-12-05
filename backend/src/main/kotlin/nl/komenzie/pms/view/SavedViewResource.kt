package nl.komenzie.pms.view

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.view.SavedViewDto
import nl.komenzie.pms.shared.view.UpdateSavedViewRequest
import java.util.UUID

@Path(ApiPaths.VIEWS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class SavedViewResource(
    private val views: SavedViewService,
    private val currentUser: CurrentUser,
) {
    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateSavedViewRequest,
    ): SavedViewDto = views.update(id, request, currentUser.caller())

    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = views.delete(id, currentUser.caller())
}
