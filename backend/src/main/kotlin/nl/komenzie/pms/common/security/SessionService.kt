package nl.komenzie.pms.common.security

import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import jakarta.ws.rs.core.NewCookie
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.user.AppUserEntity
import nl.komenzie.pms.user.UserSessionEntity
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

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
