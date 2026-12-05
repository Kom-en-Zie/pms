package nl.komenzie.pms.notification

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.persistence.asJsonObject
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.notification.NotificationSettings
import nl.komenzie.pms.user.UserSettingEntity
import nl.komenzie.pms.user.UserSettingId
import java.time.Instant
import java.util.UUID

@ApplicationScoped
class NotificationService(
    private val changes: ChangePublisher,
) {
    /** Notifies [userId] about something [actorId] did. People are never notified of their own actions. */
    @Transactional(Transactional.TxType.MANDATORY)
    fun notify(
        userId: UUID,
        type: String,
        actorId: UUID?,
        spaceId: UUID?,
        taskId: UUID?,
        data: JsonObject = JsonObject(emptyMap()),
    ) {
        if (userId == actorId || type in mutedTypes(userId)) return
        val notification =
            NotificationEntity().also {
                it.userId = userId
                it.type = type
                it.actorId = actorId
                it.spaceId = spaceId
                it.taskId = taskId
                it.data = data.toString()
            }
        notification.persist()
        changes.publish(
            EntityType.NOTIFICATION,
            notification.id,
            ChangeOperation.CREATED,
            spaceId = null,
            actorId = actorId,
            data = PmsJson.encodeToJsonElement(NotificationDto.serializer(), notification.toDto()),
            audienceUserId = userId,
        )
    }

    /** The types the user muted in their settings ([NotificationSettings.MUTED_TYPES]). */
    private fun mutedTypes(userId: UUID): Set<String> {
        val raw = UserSettingEntity.findById(UserSettingId(userId, NotificationSettings.MUTED_TYPES))?.value ?: return emptySet()
        return runCatching {
            PmsJson
                .parseToJsonElement(
                    raw,
                ).jsonArray
                .mapTo(HashSet()) { it.jsonPrimitive.content }
        }.getOrDefault(emptySet())
    }

    @Transactional
    fun mine(
        userId: UUID,
        unreadOnly: Boolean,
        limit: Int,
    ): List<NotificationDto> {
        val query =
            if (unreadOnly) {
                NotificationEntity.find("userId = ?1 and readAt is null order by createdAt desc", userId)
            } else {
                NotificationEntity.find("userId = ?1 order by createdAt desc", userId)
            }
        return query.page(0, limit.coerceIn(1, 200)).list().map { it.toDto() }
    }

    @Transactional
    fun markRead(
        userId: UUID,
        id: UUID,
    ) {
        val notification =
            NotificationEntity.findById(id)?.takeIf { it.userId == userId } ?: throw NotFoundProblem("notification.not_found")
        if (notification.readAt == null) {
            notification.readAt = Instant.now()
            changes.publish(EntityType.NOTIFICATION, id, ChangeOperation.UPDATED, null, userId, audienceUserId = userId)
        }
    }

    @Transactional
    fun markAllRead(userId: UUID) {
        val updated = NotificationEntity.update("readAt = ?1 where userId = ?2 and readAt is null", Instant.now(), userId)
        if (updated > 0) changes.publish(EntityType.NOTIFICATION, userId, ChangeOperation.UPDATED, null, userId, audienceUserId = userId)
    }
}

fun NotificationEntity.toDto() =
    NotificationDto(
        id = id.toShared(),
        type = type,
        actorId = actorId?.toShared(),
        spaceId = spaceId?.toShared(),
        taskId = taskId?.toShared(),
        data = data.asJsonObject(),
        createdAt = createdAt.toShared(),
        readAt = readAt?.toShared(),
    )
