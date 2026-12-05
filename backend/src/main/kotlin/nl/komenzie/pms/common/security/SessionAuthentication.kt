package nl.komenzie.pms.common.security

import io.quarkus.security.AuthenticationFailedException
import io.quarkus.security.identity.AuthenticationRequestContext
import io.quarkus.security.identity.IdentityProvider
import io.quarkus.security.identity.IdentityProviderManager
import io.quarkus.security.identity.SecurityIdentity
import io.quarkus.security.identity.request.AuthenticationRequest
import io.quarkus.security.identity.request.BaseAuthenticationRequest
import io.quarkus.security.runtime.QuarkusPrincipal
import io.quarkus.security.runtime.QuarkusSecurityIdentity
import io.quarkus.vertx.http.runtime.security.ChallengeData
import io.quarkus.vertx.http.runtime.security.HttpAuthenticationMechanism
import io.quarkus.vertx.http.runtime.security.HttpCredentialTransport
import io.quarkus.vertx.http.runtime.security.HttpSecurityUtils
import io.smallrye.mutiny.Uni
import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped

class SessionTokenAuthenticationRequest(
    val token: String,
) : BaseAuthenticationRequest()

/**
 * Authenticates requests (REST and the WebSocket upgrade) with the PMS session cookie, or with
 * `Authorization: Bearer <session token>` for future mobile clients.
 *
 * It runs before the OIDC mechanism, which is only used for the Planning Center login handshake,
 * so unauthenticated API calls get a plain 401 instead of a redirect.
 */
@ApplicationScoped
class SessionAuthenticationMechanism(
    private val config: AuthConfig,
) : HttpAuthenticationMechanism {
    override fun authenticate(
        context: RoutingContext,
        identityProviderManager: IdentityProviderManager,
    ): Uni<SecurityIdentity> {
        val token =
            context
                .request()
                .getCookie(config.session().cookieName())
                ?.value
                ?.takeIf { it.isNotBlank() }
                ?: context
                    .request()
                    .getHeader("Authorization")
                    ?.takeIf { it.startsWith("Bearer ", ignoreCase = true) }
                    ?.substring(7)
                    ?.trim()
                ?: return Uni.createFrom().nullItem()
        return identityProviderManager.authenticate(
            HttpSecurityUtils.setRoutingContextAttribute(SessionTokenAuthenticationRequest(token), context),
        )
    }

    override fun getChallenge(context: RoutingContext): Uni<ChallengeData> = Uni.createFrom().item(ChallengeData(401))

    override fun getCredentialTypes(): Set<Class<out AuthenticationRequest>> = setOf(SessionTokenAuthenticationRequest::class.java)

    override fun getCredentialTransport(context: RoutingContext): Uni<HttpCredentialTransport> =
        Uni.createFrom().item(HttpCredentialTransport(HttpCredentialTransport.Type.COOKIE, config.session().cookieName()))

    override fun getPriority(): Int = HttpAuthenticationMechanism.DEFAULT_PRIORITY + 100
}

@ApplicationScoped
class SessionIdentityProvider(
    private val sessions: SessionService,
) : IdentityProvider<SessionTokenAuthenticationRequest> {
    override fun getRequestType(): Class<SessionTokenAuthenticationRequest> = SessionTokenAuthenticationRequest::class.java

    override fun authenticate(
        request: SessionTokenAuthenticationRequest,
        context: AuthenticationRequestContext,
    ): Uni<SecurityIdentity> =
        context.runBlocking {
            val session = sessions.validate(request.token) ?: throw AuthenticationFailedException("Invalid or expired session")
            QuarkusSecurityIdentity
                .builder()
                .setPrincipal(QuarkusPrincipal(session.userId.toString()))
                .addRole(Roles.USER)
                .apply { if (session.isAdmin) addRole(Roles.ADMIN) }
                .addAttribute(SESSION_ATTRIBUTE, session)
                .build()
        }
}
