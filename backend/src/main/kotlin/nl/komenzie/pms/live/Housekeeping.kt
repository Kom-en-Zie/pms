package nl.komenzie.pms.live

import io.quarkus.scheduler.Scheduled
import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.attachment.AttachmentTrashService
import nl.komenzie.pms.user.UserSessionEntity
import java.time.Duration
import java.time.Instant

/** Removes data that is only useful for a while. */
@ApplicationScoped
class Housekeeping(
    private val attachmentTrash: AttachmentTrashService,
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
        // Deleted files can be restored for a while, then they go for good.
        attachmentTrash.purgeDeletedBefore(now.minus(DELETED_ATTACHMENT_RETENTION))
    }

    companion object {
        /** Clients offline for longer than this reload everything when they reconnect. */
        val CHANGE_EVENT_RETENTION: Duration = Duration.ofDays(7)

        val DELETED_ATTACHMENT_RETENTION: Duration = Duration.ofDays(30)
    }
}
