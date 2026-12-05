package nl.komenzie.pms.live

import io.quarkus.scheduler.Scheduled
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.attachment.AttachmentEntity
import nl.komenzie.pms.attachment.LocalAttachmentStorage
import nl.komenzie.pms.user.UserSessionEntity
import java.time.Duration
import java.time.Instant

/** Removes data that is only useful for a while. */
@ApplicationScoped
class Housekeeping(
    private val storage: LocalAttachmentStorage,
) {
    @Scheduled(every = "1h", delayed = "1m")
    @Transactional
    fun cleanUp() {
        val now = Instant.now()
        UserSessionEntity.delete("expiresAt < ?1 or revokedAt < ?2", now, now.minus(Duration.ofDays(1)))
        // Keep the newest event, so `seq` keeps counting from where it was.
        ChangeEventEntity.delete(
            "occurredAt < ?1 and seq < (select max(e.seq) from ChangeEventEntity e)",
            now.minus(CHANGE_EVENT_RETENTION),
        )
        // Deleted files are kept for a while (recoverable from the database), then their bytes go.
        for (attachment in AttachmentEntity.list("deletedAt < ?1", now.minus(DELETED_ATTACHMENT_RETENTION))) {
            storage.delete(attachment.storageKey)
            attachment.delete()
        }
    }

    companion object {
        /** Clients offline for longer than this reload everything when they reconnect. */
        val CHANGE_EVENT_RETENTION: Duration = Duration.ofDays(7)

        val DELETED_ATTACHMENT_RETENTION: Duration = Duration.ofDays(30)
    }
}
