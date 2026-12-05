package nl.komenzie.pms.user

import io.quarkus.security.Authenticated
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import jakarta.ws.rs.GET
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.core.MediaType
import nl.komenzie.pms.common.error.ForbiddenProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.security.CurrentUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.shared.auth.DEVELOPMENT_USERNAME
import nl.komenzie.pms.shared.user.MeDto
import java.time.Instant
import java.util.UUID

/** Who logged in, according to the identity provider. */
data class LoginIdentity(
    val provider: AuthProvider,
    val issuer: String,
    val subject: String,
    val externalId: String?,
    val displayName: String,
    val email: String?,
    val avatarUrl: String?,
    /** True: make this user a system administrator. False/null: leave the flag as it is. */
    val grantAdmin: Boolean = false,
)

@ApplicationScoped
class UserService {
    /**
     * Finds or creates the user for a login identity and refreshes their profile from it.
     * Fails for deactivated users.
     */
    @Transactional
    fun login(identity: LoginIdentity): AppUserEntity {
        val now = Instant.now()
        val stored =
            UserIdentityEntity.findByIssuerAndSubject(identity.issuer, identity.subject)
                ?: run {
                    val created = AppUserEntity().also { it.displayName = identity.displayName.trim().take(200) }
                    created.persist()
                    UserIdentityEntity()
                        .also {
                            it.userId = created.id
                            it.provider = identity.provider
                            it.issuer = identity.issuer
                            it.subject = identity.subject
                        }.also { it.persist() }
                }
        val user = AppUserEntity.findById(stored.userId)!!
        if (!user.isActive) throw ForbiddenProblem("auth.user_inactive", "This account has been deactivated")
        stored.lastLoginAt = now
        stored.externalId = identity.externalId ?: stored.externalId
        user.displayName =
            identity.displayName
                .trim()
                .take(200)
                .ifBlank { user.displayName }
        user.email = identity.email
        user.avatarUrl = identity.avatarUrl
        if (identity.grantAdmin) user.isAdmin = true
        user.lastLoginAt = now
        user.updatedAt = now
        return user
    }

    @Transactional
    fun me(
        userId: UUID,
        provider: AuthProvider,
    ): MeDto {
        val user = AppUserEntity.findById(userId) ?: throw NotFoundProblem("user.not_found")
        return MeDto(user = user.toDto(), email = user.email, isAdmin = user.isAdmin, provider = provider)
    }

    companion object {
        /** The development login. Its issuer can never collide with a real OIDC issuer (not a URL). */
        val DEVELOPMENT_IDENTITY =
            LoginIdentity(
                provider = AuthProvider.DEVELOPMENT,
                issuer = "urn:pms:development",
                subject = DEVELOPMENT_USERNAME,
                externalId = null,
                displayName = DEVELOPMENT_USERNAME,
                email = null,
                avatarUrl = null,
                grantAdmin = true,
            )
    }
}

@Path(ApiPaths.ME)
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
class MeResource(
    private val users: UserService,
    private val currentUser: CurrentUser,
) {
    @GET
    fun me(): MeDto = users.me(currentUser.userId, currentUser.session.provider)
}
