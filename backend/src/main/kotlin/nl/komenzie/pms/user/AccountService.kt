package nl.komenzie.pms.user

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import nl.komenzie.pms.common.error.ConflictProblem
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.AuthenticatedSession
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationSettings
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.user.SessionDto
import nl.komenzie.pms.shared.user.UpdateUserRequest
import nl.komenzie.pms.shared.user.UserAccountDto
import nl.komenzie.pms.shared.user.UserDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.space.Guards
import java.time.Instant
import java.util.UUID

/** Users (for pickers and administration), personal settings and sessions. */
@ApplicationScoped
class AccountService(
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Active users, for assignee and grant pickers. Profiles only; no email addresses. */
    @Transactional
    fun users(query: String?): List<UserDto> =
        AppUserEntity
            .list("isActive = true order by lower(displayName)")
            .filter { query.isNullOrBlank() || it.displayName.contains(query.trim(), ignoreCase = true) }
            .map { it.toDto() }

    @Transactional
    fun accounts(caller: Caller): List<UserAccountDto> {
        guards.requireAdmin(caller)
        return AppUserEntity.list("order by lower(displayName)").map { it.toAccountDto() }
    }

    /** Administrators only. You can't remove your own admin rights or deactivate yourself. */
    @Transactional
    fun update(
        id: UUID,
        request: UpdateUserRequest,
        caller: Caller,
    ): UserAccountDto {
        guards.requireAdmin(caller)
        val user = AppUserEntity.findById(id) ?: throw NotFoundProblem("user.not_found")
        if (id == caller.userId && (request.isAdmin == false || request.isActive == false)) {
            throw ConflictProblem("user.cannot_change_self", "Ask another administrator to do this")
        }
        request.isAdmin?.let { user.isAdmin = it }
        request.isActive?.let { active ->
            user.isActive = active
            if (!active) UserSessionEntity.update("revokedAt = ?1 where userId = ?2 and revokedAt is null", Instant.now(), id)
        }
        user.updatedAt = Instant.now()
        db.flush()
        changes.publish(
            EntityType.USER,
            id,
            ChangeOperation.UPDATED,
            null,
            caller.userId,
            PmsJson.encodeToJsonElement(UserDto.serializer(), user.toDto()),
        )
        return user.toAccountDto()
    }

    // --- Personal settings ---------------------------------------------------------------------

    @Transactional
    fun settings(userId: UUID): Map<String, JsonElement> =
        UserSettingEntity.list("id.userId", userId).associate { it.id.key!! to PmsJson.parseToJsonElement(it.value) }

    @Transactional
    fun putSetting(
        userId: UUID,
        key: String,
        value: JsonElement,
    ): Map<String, JsonElement> {
        if (!KEY.matches(key) || key.length > 100) throw ValidationProblem(listOf(ValidationError("key", ValidationError.INVALID_FORMAT)))
        if (value.toString().length > 10_000) throw ValidationProblem(listOf(ValidationError("value", ValidationError.TOO_LONG)))
        if (key == NotificationSettings.MUTED_TYPES) {
            val types = (value as? JsonArray)?.map { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            if (types == null || types.any { it !in NotificationTypes.all }) {
                throw ValidationProblem(listOf(ValidationError("value", ValidationError.INVALID_VALUE)))
            }
        }
        val setting =
            UserSettingEntity.findById(UserSettingId(userId, key))
                ?: UserSettingEntity().also {
                    it.id = UserSettingId(userId, key)
                    it.value = "null"
                    it.persist()
                }
        setting.value = value.toString()
        setting.updatedAt = Instant.now()
        db.flush()
        return settings(userId)
    }

    @Transactional
    fun deleteSetting(
        userId: UUID,
        key: String,
    ) {
        UserSettingEntity.deleteById(UserSettingId(userId, key))
    }

    // --- Sessions ------------------------------------------------------------------------------

    @Transactional
    fun sessions(session: AuthenticatedSession): List<SessionDto> =
        UserSessionEntity
            .list("userId = ?1 and revokedAt is null and expiresAt > ?2 order by lastSeenAt desc", session.userId, Instant.now())
            .map {
                SessionDto(
                    id = it.id.toShared(),
                    provider = it.provider,
                    userAgent = it.userAgent,
                    createdAt = it.createdAt.toShared(),
                    lastSeenAt = it.lastSeenAt.toShared(),
                    current = it.id == session.sessionId,
                )
            }

    /** Logs out one of your devices. */
    @Transactional
    fun revokeSession(
        session: AuthenticatedSession,
        id: UUID,
    ) {
        val target = UserSessionEntity.findById(id)?.takeIf { it.userId == session.userId } ?: throw NotFoundProblem("session.not_found")
        target.revokedAt = target.revokedAt ?: Instant.now()
    }

    private companion object {
        val KEY = Regex("^[a-z][a-z0-9_.]*$")
    }
}

fun AppUserEntity.toAccountDto() = UserAccountDto(user = toDto(), email = email, isAdmin = isAdmin, lastLoginAt = lastLoginAt?.toShared())
