package nl.komenzie.pms.user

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
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.notification.NotificationService
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.task.MyTaskDto
import nl.komenzie.pms.shared.user.MeDto
import nl.komenzie.pms.shared.user.SessionDto
import nl.komenzie.pms.shared.user.UpdateUserRequest
import nl.komenzie.pms.shared.user.UserAccountDto
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.shared.user.UserProfileDto
import nl.komenzie.pms.task.MyTasksService
import java.util.UUID

/** The logged-in user: profile, personal settings, devices and notifications. */
@Path(ApiPaths.ME)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class MeResource(
    private val users: UserService,
    private val accounts: AccountService,
    private val notifications: NotificationService,
    private val tasks: MyTasksService,
    private val currentUser: CurrentUser,
) {
    @GET
    fun me(): MeDto = users.me(currentUser.userId, currentUser.session.provider)

    @GET
    @Path("settings")
    fun settings(): Map<String, JsonElement> = accounts.settings(currentUser.userId)

    @PUT
    @Path("settings/{key}")
    fun putSetting(
        @PathParam("key") key: String,
        value: JsonElement,
    ): Map<String, JsonElement> = accounts.putSetting(currentUser.userId, key, value)

    @DELETE
    @Path("settings/{key}")
    fun deleteSetting(
        @PathParam("key") key: String,
    ) = accounts.deleteSetting(currentUser.userId, key)

    @GET
    @Path("sessions")
    fun sessions(): List<SessionDto> = accounts.sessions(currentUser.session)

    /** Log out one of your devices. */
    @DELETE
    @Path("sessions/{id}")
    fun revokeSession(
        @PathParam("id") id: UUID,
    ) = accounts.revokeSession(currentUser.session, id)

    /** Tasks assigned to you, in spaces you can see. */
    @GET
    @Path("tasks")
    fun tasks(
        @QueryParam("includeCompleted") @DefaultValue("false") includeCompleted: Boolean,
    ): List<MyTaskDto> = tasks.assignedTo(currentUser.caller(), includeCompleted)

    @GET
    @Path("notifications")
    fun notifications(
        @QueryParam("unreadOnly") @DefaultValue("false") unreadOnly: Boolean,
        @QueryParam("limit") @DefaultValue("50") limit: Int,
    ): List<NotificationDto> = notifications.mine(currentUser.userId, unreadOnly, limit)

    @POST
    @Path("notifications/{id}/read")
    fun markRead(
        @PathParam("id") id: UUID,
    ) = notifications.markRead(currentUser.userId, id)

    @POST
    @Path("notifications/read-all")
    fun markAllRead() = notifications.markAllRead(currentUser.userId)
}

@Path(ApiPaths.USERS)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class UserResource(
    private val accounts: AccountService,
    private val profiles: ProfileService,
    private val currentUser: CurrentUser,
) {
    /** Active users (profiles only), e.g. for assignee pickers. */
    @GET
    fun users(
        @QueryParam("q") query: String?,
    ): List<UserDto> = accounts.users(query)

    /** All users with account details. Administrators only. */
    @GET
    @Path("accounts")
    fun accounts(): List<UserAccountDto> = accounts.accounts(currentUser.caller())

    /** Someone's teams and the open tasks of theirs you can see: the card behind an @-mention. */
    @GET
    @Path("{id}")
    fun profile(
        @PathParam("id") id: UUID,
    ): UserProfileDto = profiles.profile(id, currentUser.caller())

    /** Make someone an administrator, or (de)activate them. Administrators only. */
    @PATCH
    @Path("{id}")
    fun update(
        @PathParam("id") id: UUID,
        request: UpdateUserRequest,
    ): UserAccountDto = accounts.update(id, request, currentUser.caller())
}
