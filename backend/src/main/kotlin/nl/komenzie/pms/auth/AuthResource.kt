package nl.komenzie.pms.auth

import jakarta.annotation.security.PermitAll
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.POST
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.Context
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.security.AuthConfig
import nl.komenzie.pms.common.security.SessionService
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.auth.AuthOptionsDto
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.shared.auth.DEVELOPMENT_USERNAME
import nl.komenzie.pms.shared.auth.DevelopmentLoginDto
import nl.komenzie.pms.user.UserService

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
class AuthResource(
    private val config: AuthConfig,
    private val sessions: SessionService,
    private val users: UserService,
) {
    /** What the login screen should offer. */
    @GET
    @Path(ApiPaths.AUTH_OPTIONS)
    @PermitAll
    fun options() =
        AuthOptionsDto(
            planningCenter = config.planningCenter().enabled(),
            developmentLogin = if (config.devLogin().enabled()) DevelopmentLoginDto(DEVELOPMENT_USERNAME) else null,
        )

    /** Log in as "developer-admin", a system administrator. Only when explicitly enabled. */
    @POST
    @Path(ApiPaths.AUTH_DEV_LOGIN)
    @PermitAll
    fun devLogin(
        @HeaderParam(HttpHeaders.USER_AGENT) userAgent: String?,
    ): Response {
        if (!config.devLogin().enabled()) throw NotFoundProblem("auth.dev_login_disabled")
        val user = users.login(UserService.DEVELOPMENT_IDENTITY)
        val session = sessions.create(user.id, AuthProvider.DEVELOPMENT, userAgent)
        return Response
            .ok(users.me(user.id, AuthProvider.DEVELOPMENT))
            .cookie(sessions.cookie(session.token))
            .build()
    }

    /** End the current session (this device only). Always succeeds. */
    @POST
    @Path(ApiPaths.AUTH_LOGOUT)
    @PermitAll
    fun logout(
        @Context headers: HttpHeaders,
    ): Response {
        headers.cookies[config.session().cookieName()]
            ?.value
            ?.takeIf { it.isNotBlank() }
            ?.let(sessions::revoke)
        return Response.noContent().cookie(sessions.expiredCookie()).build()
    }
}
