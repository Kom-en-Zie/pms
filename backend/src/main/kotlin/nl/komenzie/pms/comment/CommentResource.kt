package nl.komenzie.pms.comment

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
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import java.util.UUID

@Path(ApiPaths.COMMENTS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class CommentResource(
    private val comments: CommentService,
    private val currentUser: CurrentUser,
) {
    /** Only the author. */
    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateCommentRequest,
    ): CommentDto = comments.update(id, request, currentUser.caller())

    /** The author or a manager. */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = comments.delete(id, currentUser.caller())
}
