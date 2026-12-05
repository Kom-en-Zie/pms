package nl.komenzie.pms.attachment

import io.quarkus.security.Authenticated
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.DefaultValue
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.PATCH
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.comment.CommentService
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.link.ExternalLinkService
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.UpdateCommentRequest
import nl.komenzie.pms.shared.view.SavedViewDto
import nl.komenzie.pms.shared.view.UpdateSavedViewRequest
import nl.komenzie.pms.view.SavedViewService
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID

@Path(ApiPaths.ATTACHMENTS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
class AttachmentResource(
    private val attachments: AttachmentService,
    private val currentUser: CurrentUser,
) {
    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): AttachmentDto = attachments.get(id, currentUser.caller())

    /**
     * The file itself. Only well-known safe types are shown inline; everything else is a download,
     * so an uploaded HTML or SVG file can never run script on the PMS origin.
     */
    @GET
    @Path("{id}/content")
    @Produces(MediaType.WILDCARD)
    fun content(
        @PathParam("id") id: UUID,
        @HeaderParam(HttpHeaders.IF_NONE_MATCH) ifNoneMatch: String?,
    ): Response {
        val file = attachments.download(id, currentUser.caller())
        val etag = "\"${file.sha256}\""
        if (ifNoneMatch == etag) return Response.notModified().header(HttpHeaders.ETAG, etag).build()
        val inline = isInlineSafe(file.contentType)
        val builder =
            Response
                .ok(file.path.toFile(), if (inline) file.contentType else MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.ETAG, etag)
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Disposition", contentDisposition(if (inline) "inline" else "attachment", file.fileName))
        // Browsers' PDF viewers don't work in a sandbox; PDFs can't reach the page's DOM anyway.
        if (file.contentType !=
            "application/pdf"
        ) {
            builder.header("Content-Security-Policy", "sandbox; default-src 'none'; img-src 'self'; media-src 'self'")
        }
        return builder.build()
    }

    /**
     * Removes the file everywhere it is used (uploader with EDIT, or MANAGE). Restorable for 30
     * days, unless `permanent=true`: then it is gone for good right away (also from the deleted
     * list). Clients should confirm a permanent delete first, as it can't be undone.
     */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
        @QueryParam("permanent") @DefaultValue("false") permanent: Boolean,
    ) = if (permanent) attachments.deletePermanently(id, currentUser.caller()) else attachments.delete(id, currentUser.caller())

    /** Brings a deleted file back everywhere it was used (uploader with EDIT, or MANAGE). */
    @POST
    @Path("{id}/restore")
    fun restore(
        @PathParam("id") id: UUID,
    ): AttachmentDto = attachments.restore(id, currentUser.caller())

    companion object {
        private val INLINE_TYPES =
            setOf("image/png", "image/jpeg", "image/gif", "image/webp", "image/avif", "application/pdf", "text/plain")

        fun isInlineSafe(contentType: String) =
            contentType in INLINE_TYPES || contentType.startsWith("video/") || contentType.startsWith("audio/")

        fun contentDisposition(
            type: String,
            fileName: String,
        ): String {
            val ascii = fileName.map { if (it.code in 32..126 && it != '"' && it != '\\') it else '_' }.joinToString("")
            val encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20")
            return "$type; filename=\"$ascii\"; filename*=UTF-8''$encoded"
        }
    }
}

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
