package nl.komenzie.pms.activity

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonObject
import nl.komenzie.pms.common.persistence.asJsonObject
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.activity.ActivityDto
import java.util.UUID

/** Writes and reads the human-readable history of spaces, lists and tasks. */
@ApplicationScoped
class ActivityService {
    @Transactional(Transactional.TxType.MANDATORY)
    fun record(
        type: String,
        actorId: UUID?,
        spaceId: UUID,
        listId: UUID? = null,
        taskId: UUID? = null,
        data: JsonObject = JsonObject(emptyMap()),
    ) {
        ActivityEntity()
            .also {
                it.type = type
                it.actorId = actorId
                it.spaceId = spaceId
                it.listId = listId
                it.taskId = taskId
                it.data = data.toString()
            }.persist()
    }

    /**
     * Newest first. [before] is the id of the oldest entry the client already has (ids are
     * time-ordered UUIDv7), for paging back in time.
     */
    @Transactional
    fun list(
        column: String,
        id: UUID,
        before: UUID?,
        limit: Int,
    ): List<ActivityDto> {
        val size = limit.coerceIn(1, 200)
        val query =
            if (before == null) {
                ActivityEntity.find("$column = ?1 order by id desc", id)
            } else {
                ActivityEntity.find("$column = ?1 and id < ?2 order by id desc", id, before)
            }
        return query.page(0, size).list().map { it.toDto() }
    }
}

fun ActivityEntity.toDto() =
    ActivityDto(
        id = id.toShared(),
        occurredAt = occurredAt.toShared(),
        actorId = actorId?.toShared(),
        spaceId = spaceId.toShared(),
        listId = listId?.toShared(),
        taskId = taskId?.toShared(),
        type = type,
        data = data.asJsonObject(),
    )
