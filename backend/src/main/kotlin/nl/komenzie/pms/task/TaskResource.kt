package nl.komenzie.pms.task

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
import nl.komenzie.pms.attachment.TaskAttachmentService
import nl.komenzie.pms.comment.CommentReadService
import nl.komenzie.pms.comment.CommentService
import nl.komenzie.pms.common.api.created
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.link.ExternalLinkService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.attachment.TaskAttachmentDto
import nl.komenzie.pms.shared.comment.CommentDto
import nl.komenzie.pms.shared.comment.CommentsReadDto
import nl.komenzie.pms.shared.comment.CreateCommentRequest
import nl.komenzie.pms.shared.link.CreateExternalLinkRequest
import nl.komenzie.pms.shared.link.ExternalLinkDto
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.task.ChangeStageRequest
import nl.komenzie.pms.shared.task.CreateRelationRequest
import nl.komenzie.pms.shared.task.MoveTaskRequest
import nl.komenzie.pms.shared.task.TaskDto
import nl.komenzie.pms.shared.task.TaskRelationDto
import nl.komenzie.pms.shared.task.UpdateTaskRequest
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.space.Guards
import org.jboss.resteasy.reactive.RestForm
import org.jboss.resteasy.reactive.multipart.FileUpload
import java.util.UUID

@Path(ApiPaths.TASKS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class TaskResource(
    private val tasks: TaskService,
    private val moves: TaskMoveService,
    private val stages: TaskStageService,
    private val people: TaskPeopleService,
    private val taskProperties: TaskPropertyService,
    private val relations: TaskRelationService,
    private val comments: CommentService,
    private val commentReads: CommentReadService,
    private val taskAttachments: TaskAttachmentService,
    private val links: ExternalLinkService,
    private val activity: ActivityService,
    private val guards: Guards,
    private val currentUser: CurrentUser,
) {
    @GET
    @Path("{id}")
    fun get(
        @PathParam("id") id: UUID,
    ): TaskDto = tasks.get(id, currentUser.caller())

    /** Find a task by its number (`#123`). */
    @GET
    @Path("number/{number}")
    fun byNumber(
        @PathParam("number") number: Long,
    ): TaskDto = tasks.getByNumber(number, currentUser.caller())

    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateTaskRequest,
    ): TaskDto = tasks.update(id, request, currentUser.caller())

    /** Deletes the task and its subtasks. Archive it (PATCH) to keep the history. */
    @DELETE
    @Path("{id}")
    fun delete(
        @PathParam("id") id: UUID,
    ) = tasks.delete(id, currentUser.caller())

    @POST
    @Path("{id}/move")
    fun move(
        @PathParam("id") id: UUID,
        request: MoveTaskRequest,
    ): TaskDto = moves.move(id, request, currentUser.caller())

    @PUT
    @Path("{id}/stage")
    fun changeStage(
        @PathParam("id") id: UUID,
        request: ChangeStageRequest,
    ): TaskDto = stages.changeStage(id, request.stageId.toJava(), currentUser.caller())

    @PUT
    @Path("{id}/assignees/{userId}")
    fun addAssignee(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ): TaskDto = people.addAssignee(id, userId, currentUser.caller())

    @DELETE
    @Path("{id}/assignees/{userId}")
    fun removeAssignee(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ): TaskDto = people.removeAssignee(id, userId, currentUser.caller())

    @PUT
    @Path("{id}/watchers/{userId}")
    fun watch(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ): TaskDto = people.setWatching(id, userId, true, currentUser.caller())

    @DELETE
    @Path("{id}/watchers/{userId}")
    fun unwatch(
        @PathParam("id") id: UUID,
        @PathParam("userId") userId: UUID,
    ): TaskDto = people.setWatching(id, userId, false, currentUser.caller())

    /** Sets a property value; the body is a type-tagged `PropertyValue`. */
    @PUT
    @Path("{id}/properties/{propertyId}")
    fun setProperty(
        @PathParam("id") id: UUID,
        @PathParam("propertyId") propertyId: UUID,
        value: PropertyValue,
    ): TaskDto = taskProperties.setProperty(id, propertyId, value, currentUser.caller())

    @DELETE
    @Path("{id}/properties/{propertyId}")
    fun clearProperty(
        @PathParam("id") id: UUID,
        @PathParam("propertyId") propertyId: UUID,
    ): TaskDto = taskProperties.clearProperty(id, propertyId, currentUser.caller())

    @GET
    @Path("{id}/relations")
    fun relations(
        @PathParam("id") id: UUID,
    ): List<TaskRelationDto> = relations.relations(id, currentUser.caller())

    @POST
    @Path("{id}/relations")
    fun addRelation(
        @PathParam("id") id: UUID,
        request: CreateRelationRequest,
    ): Response = created(relations.addRelation(id, request, currentUser.caller()))

    @DELETE
    @Path("{id}/relations/{relationId}")
    fun deleteRelation(
        @PathParam("id") id: UUID,
        @PathParam("relationId") relationId: UUID,
    ) = relations.deleteRelation(id, relationId, currentUser.caller())

    @GET
    @Path("{id}/comments")
    fun comments(
        @PathParam("id") id: UUID,
    ): List<CommentDto> = comments.ofTask(id, currentUser.caller())

    @POST
    @Path("{id}/comments")
    fun addComment(
        @PathParam("id") id: UUID,
        request: CreateCommentRequest,
    ): Response = created(comments.create(id, request, currentUser.caller()))

    /** Up to when the caller has read the comments (the unread dot). */
    @GET
    @Path("{id}/comments/read")
    fun commentsRead(
        @PathParam("id") id: UUID,
    ): CommentsReadDto = commentReads.get(id, currentUser.caller())

    /** Marks the comments read up to the newest one seen. Only moves forward. */
    @PUT
    @Path("{id}/comments/read")
    fun markCommentsRead(
        @PathParam("id") id: UUID,
        request: CommentsReadDto,
    ): CommentsReadDto = commentReads.markRead(id, request, currentUser.caller())

    /** People who can be @-mentioned on this task (they can see it), filtered by name. */
    @GET
    @Path("{id}/mentionable")
    fun mentionable(
        @PathParam("id") id: UUID,
        @QueryParam("q") query: String?,
    ): List<UserDto> = comments.mentionable(id, query, currentUser.caller())

    /** The attachments section: every file the task uses, and where. */
    @GET
    @Path("{id}/attachments")
    fun attachments(
        @PathParam("id") id: UUID,
    ): List<TaskAttachmentDto> = taskAttachments.ofTask(id, currentUser.caller())

    /** Upload a file straight into the attachments section (multipart field `file`). */
    @POST
    @Path("{id}/attachments")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    fun upload(
        @PathParam("id") id: UUID,
        @RestForm("file") file: FileUpload?,
    ): Response = created(taskAttachments.uploadToTask(id, file, currentUser.caller()))

    @DELETE
    @Path("{id}/attachments/{attachmentId}")
    fun removeUpload(
        @PathParam("id") id: UUID,
        @PathParam("attachmentId") attachmentId: UUID,
    ) = taskAttachments.removeFromTask(id, attachmentId, currentUser.caller())

    @GET
    @Path("{id}/links")
    fun links(
        @PathParam("id") id: UUID,
    ): List<ExternalLinkDto> = links.list(ExternalLinkService.Owner(taskId = id), currentUser.caller())

    @POST
    @Path("{id}/links")
    fun createLink(
        @PathParam("id") id: UUID,
        request: CreateExternalLinkRequest,
    ): Response = created(links.create(ExternalLinkService.Owner(taskId = id), request, currentUser.caller()))

    @GET
    @Path("{id}/activity")
    fun activity(
        @PathParam("id") id: UUID,
        @QueryParam("before") before: UUID?,
        @QueryParam("limit") @DefaultValue("50") limit: Int,
    ): List<ActivityDto> {
        guards.task(id, currentUser.caller(), PermissionLevel.VIEW)
        return activity.list("taskId", id, before, limit)
    }
}
