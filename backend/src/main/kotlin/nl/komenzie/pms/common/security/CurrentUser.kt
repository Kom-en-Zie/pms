package nl.komenzie.pms.common.security

import io.quarkus.security.UnauthorizedException
import io.quarkus.security.identity.SecurityIdentity
import jakarta.enterprise.context.RequestScoped
import nl.komenzie.pms.shared.access.AccessSubject
import nl.komenzie.pms.space.AccessService
import java.util.UUID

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
