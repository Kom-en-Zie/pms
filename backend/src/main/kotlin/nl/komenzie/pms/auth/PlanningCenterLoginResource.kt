package nl.komenzie.pms.auth

import io.quarkus.oidc.AccessTokenCredential
import io.quarkus.oidc.AuthorizationCodeFlow
import io.quarkus.oidc.IdToken
import io.quarkus.oidc.OidcSession
import io.quarkus.security.Authenticated
import jakarta.inject.Inject
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.Path
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.security.AuthConfig
import nl.komenzie.pms.shared.api.ApiPaths
import org.eclipse.microprofile.jwt.JsonWebToken

/**
 * Turns a completed Planning Center (OIDC) login into a PMS session.
 *
 * quarkus-oidc runs the authorization code flow (state, nonce, PKCE, id token validation) for this
 * one endpoint only. Once the person is known, PMS creates its own session and drops the OIDC
 * session, so every other request uses the same session mechanism as the development login.
 */
@Path(ApiPaths.AUTH_PLANNING_CENTER)
class PlanningCenterLoginResource {
    @Inject
    lateinit var config: AuthConfig

    @Inject
    lateinit var login: PlanningCenterLoginService

    @Inject
    @IdToken
    lateinit var idToken: JsonWebToken

    @Inject
    lateinit var accessToken: AccessTokenCredential

    @Inject
    lateinit var oidcSession: OidcSession

    @GET
    @Path("login")
    @AuthorizationCodeFlow
    @Authenticated
    fun login(
        @HeaderParam(HttpHeaders.USER_AGENT) userAgent: String?,
    ): Response {
        if (!config.planningCenter().enabled()) throw NotFoundProblem("auth.planning_center_disabled")
        val result = login.complete(idToken, accessToken.token, userAgent)
        // The OIDC session was only needed for the handshake.
        oidcSession.logout().await().indefinitely()
        val redirect = Response.status(Response.Status.SEE_OTHER)
        return when (result) {
            is LoginResult.Success -> redirect.header(HttpHeaders.LOCATION, "/").cookie(result.cookie).build()
            is LoginResult.Denied -> redirect.header(HttpHeaders.LOCATION, "/?login_error=${result.code}").build()
        }
    }
}
