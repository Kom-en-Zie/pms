package nl.komenzie.pms.user

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.shared.user.UserDto
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "app_user")
class AppUserEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<AppUserEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var displayName: String
    var email: String? = null
    var avatarUrl: String? = null
    var isAdmin: Boolean = false
    var isActive: Boolean = true
    var lastLoginAt: Instant? = null
    var createdAt: Instant = Instant.now()
    var updatedAt: Instant = Instant.now()

    @Version
    var version: Long = 0

    fun toDto() = UserDto(id = id.toShared(), displayName = displayName, avatarUrl = avatarUrl, isActive = isActive)
}

@Entity
@Table(name = "user_identity")
class UserIdentityEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<UserIdentityEntity, UUID> {
        fun findByIssuerAndSubject(
            issuer: String,
            subject: String,
        ): UserIdentityEntity? = find("issuer = ?1 and subject = ?2", issuer, subject).firstResult()
    }

    @Id
    var id: UUID = newId()
    lateinit var userId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var provider: AuthProvider
    lateinit var issuer: String
    lateinit var subject: String
    var externalId: String? = null
    var createdAt: Instant = Instant.now()
    var lastLoginAt: Instant? = null
}

@Entity
@Table(name = "user_session")
class UserSessionEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<UserSessionEntity, UUID> {
        fun findByTokenHash(hash: ByteArray): UserSessionEntity? = find("tokenHash", hash).firstResult()
    }

    @Id
    var id: UUID = newId()
    lateinit var userId: UUID
    lateinit var tokenHash: ByteArray

    @Enumerated(EnumType.STRING)
    lateinit var provider: AuthProvider
    var userAgent: String? = null
    var createdAt: Instant = Instant.now()
    var lastSeenAt: Instant = Instant.now()
    lateinit var expiresAt: Instant
    var revokedAt: Instant? = null

    fun isValidAt(now: Instant) = revokedAt == null && expiresAt.isAfter(now)
}

@Embeddable
data class UserSettingId(
    var userId: UUID? = null,
    var key: String? = null,
) : Serializable

@Entity
@Table(name = "user_setting")
class UserSettingEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<UserSettingEntity, UserSettingId>

    @EmbeddedId
    lateinit var id: UserSettingId

    /** Raw JSON. */
    @JdbcTypeCode(SqlTypes.JSON)
    lateinit var value: String
    var updatedAt: Instant = Instant.now()
}
