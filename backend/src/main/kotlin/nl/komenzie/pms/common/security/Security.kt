package nl.komenzie.pms.common.security

import io.quarkus.runtime.LaunchMode
import io.quarkus.runtime.StartupEvent
import io.quarkus.security.AuthenticationFailedException
import io.quarkus.security.UnauthorizedException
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
import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
import io.smallrye.mutiny.Uni
import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.context.RequestScoped
import jakarta.enterprise.event.Observes
import jakarta.transaction.Transactional
import jakarta.ws.rs.core.NewCookie
import nl.komenzie.pms.shared.access.AccessSubject
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.user.AppUserEntity
import nl.komenzie.pms.user.UserSessionEntity
import org.jboss.logging.Logger
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.Optional
import java.util.UUID

object Roles {
    const val USER = "user"
    const val ADMIN = "admin"
}

@ConfigMapping(prefix = "pms.auth")
interface AuthConfig {
    fun session(): Session

    fun devLogin(): DevLogin

    fun planningCenter(): PlanningCenter

    interface Session {
        @WithDefault("pms_session")
        fun cookieName(): String

        @WithDefault("P30D")
        fun lifetime(): Duration

        /** The cookie's `Secure` flag. Only plain-http development turns it off. */
        @WithDefault("true")
        fun secureCookie(): Boolean
    }

    interface DevLogin {
        /** Offer "log in as developer-admin". On in dev and test mode only. */
        @WithDefault("false")
        fun enabled(): Boolean

        /** Second key needed to enable the development login in production mode. */
        @WithDefault("false")
        fun allowInProduction(): Boolean
    }

    interface PlanningCenter {
        @WithDefault("false")
        fun enabled(): Boolean

        /** Only people in this Planning Center organisation may log in (id token claim `organization_id`). */
        fun organizationId(): Optional<String>

        /** Planning Center person ids that become PMS administrators when they log in (bootstrap). */
        fun adminPersonIds(): Optional<List<String>>

        @WithDefault("https://api.planningcenteronline.com")
        fun apiUrl(): String
    }
}

/** What a valid session tells us about the caller. Attached to the [SecurityIdentity]. */
data class AuthenticatedSession(
    val sessionId: UUID,
    val userId: UUID,
    val isAdmin: Boolean,
    val provider: AuthProvider,
)

const val SESSION_ATTRIBUTE = "pms.session"

fun SecurityIdentity.pmsSession(): AuthenticatedSession? = getAttribute(SESSION_ATTRIBUTE)

/**
 * PMS-owned, server-side sessions (docs/adr/0010-pms-sessions-and-planning-center-login.md).
 * The client gets a random token; the database only stores its SHA-256 hash.
 */
@ApplicationScoped
class SessionService(
    private val config: AuthConfig,
) {
    private val random = SecureRandom()

    class NewSession(
        val token: String,
        val session: UserSessionEntity,
    )

    @Transactional
    fun create(
        userId: UUID,
        provider: AuthProvider,
        userAgent: String?,
    ): NewSession {
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(32).also(random::nextBytes))
        val now = Instant.now()
        val session =
            UserSessionEntity().also {
                it.userId = userId
                it.tokenHash = hash(token)
                it.provider = provider
                it.userAgent = userAgent?.take(500)
                it.createdAt = now
                it.lastSeenAt = now
                it.expiresAt = now.plus(config.session().lifetime())
            }
        session.persist()
        return NewSession(token, session)
    }

    /** The session for [token] if it is valid and its user is active. */
    @Transactional
    fun validate(token: String): AuthenticatedSession? {
        val session = UserSessionEntity.findByTokenHash(hash(token)) ?: return null
        val now = Instant.now()
        if (!session.isValidAt(now)) return null
        val user = AppUserEntity.findById(session.userId)?.takeIf { it.isActive } ?: return null
        // Coarse "last seen", so not every request writes.
        if (session.lastSeenAt.isBefore(now.minus(LAST_SEEN_RESOLUTION))) session.lastSeenAt = now
        return AuthenticatedSession(session.id, user.id, user.isAdmin, session.provider)
    }

    @Transactional
    fun revoke(token: String) {
        UserSessionEntity.findByTokenHash(hash(token))?.let { it.revokedAt = it.revokedAt ?: Instant.now() }
    }

    fun cookie(token: String): NewCookie =
        baseCookie(token)
            .maxAge(
                config
                    .session()
                    .lifetime()
                    .seconds
                    .toInt(),
            ).build()

    fun expiredCookie(): NewCookie = baseCookie("").maxAge(0).build()

    private fun baseCookie(value: String) =
        NewCookie
            .Builder(config.session().cookieName())
            .value(value)
            .path("/")
            .httpOnly(true)
            .secure(config.session().secureCookie())
            .sameSite(NewCookie.SameSite.STRICT)

    private fun hash(token: String): ByteArray = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())

    private companion object {
        val LAST_SEEN_RESOLUTION: Duration = Duration.ofMinutes(5)
    }
}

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

/** The logged-in user of the current request. Never read users from headers or parameters. */
@RequestScoped
class CurrentUser(
    private val identity: SecurityIdentity,
    private val access: AccessService,
) {
    val session: AuthenticatedSession
        get() = identity.pmsSession() ?: throw UnauthorizedException()

    val userId: UUID get() = session.userId

    val isAdmin: Boolean get() = session.isAdmin

    private var cachedCaller: Caller? = null

    /** The caller with their group memberships, for permission checks (loaded once per request). */
    fun caller(): Caller = cachedCaller ?: Caller(userId, isAdmin, access.subjectOf(session)).also { cachedCaller = it }
}

/** Who is making a request, as services need it. */
data class Caller(
    val userId: UUID,
    val isAdmin: Boolean,
    val subject: AccessSubject,
)

/** Refuses to start a production build with the development login, unless explicitly allowed. */
@ApplicationScoped
class DevelopmentLoginGuard(
    private val config: AuthConfig,
) {
    private val log = Logger.getLogger(DevelopmentLoginGuard::class.java)

    fun onStart(
        @Observes event: StartupEvent,
    ) {
        if (!config.devLogin().enabled()) return
        if (LaunchMode.current() == LaunchMode.NORMAL) {
            check(config.devLogin().allowInProduction()) {
                "The development login is enabled in production mode. Anyone could log in as an administrator. " +
                    "Disable pms.auth.dev-login.enabled, or also set pms.auth.dev-login.allow-in-production=true " +
                    "if this is a closed test environment."
            }
            log.warn("DEVELOPMENT LOGIN IS ENABLED IN PRODUCTION MODE: anyone who can reach PMS can log in as an administrator.")
        } else {
            log.info("Development login is enabled (${LaunchMode.current()} mode).")
        }
    }
}
