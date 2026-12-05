package nl.komenzie.pms.link

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.notification.ExternalLinkEntity
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.link.CreateExternalLinkRequest
import nl.komenzie.pms.shared.link.ExternalLinkDto
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.space.Guards
import java.util.UUID

/** Links from a list or task to something outside PMS (e.g. a Planning Center plan). */
@ApplicationScoped
class ExternalLinkService(
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    /** Exactly one of [listId] and [taskId]. */
    data class Owner(
        val listId: UUID? = null,
        val taskId: UUID? = null,
    )

    @Transactional
    fun list(
        owner: Owner,
        caller: Caller,
    ): List<ExternalLinkDto> {
        spaceOf(owner, caller, PermissionLevel.VIEW)
        val links =
            if (owner.listId !=
                null
            ) {
                ExternalLinkEntity.list("listId", owner.listId)
            } else {
                ExternalLinkEntity.list("taskId", owner.taskId!!)
            }
        return links.sortedBy { it.createdAt }.map { it.toDto() }
    }

    @Transactional
    fun create(
        owner: Owner,
        request: CreateExternalLinkRequest,
        caller: Caller,
    ): ExternalLinkDto {
        request.validate().throwIfAny()
        val spaceId = spaceOf(owner, caller, PermissionLevel.EDIT)
        val link =
            ExternalLinkEntity().also {
                it.provider = request.provider
                it.kind = request.kind.trim()
                it.externalId = request.externalId
                it.url = request.url
                it.title = request.title
                it.listId = owner.listId
                it.taskId = owner.taskId
                it.createdBy = caller.userId
            }
        link.persist()
        db.flush()
        val dto = link.toDto()
        changes.publish(
            EntityType.EXTERNAL_LINK,
            link.id,
            ChangeOperation.CREATED,
            spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(ExternalLinkDto.serializer(), dto),
        )
        return dto
    }

    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val link = ExternalLinkEntity.findById(id) ?: throw NotFoundProblem("link.not_found")
        val spaceId = spaceOf(Owner(link.listId, link.taskId), caller, PermissionLevel.EDIT)
        link.delete()
        db.flush()
        changes.publish(EntityType.EXTERNAL_LINK, id, ChangeOperation.DELETED, spaceId, caller.userId)
    }

    private fun spaceOf(
        owner: Owner,
        caller: Caller,
        level: PermissionLevel,
    ): UUID =
        if (owner.listId !=
            null
        ) {
            guards.list(owner.listId, caller, level).spaceId
        } else {
            guards.task(owner.taskId!!, caller, level).spaceId
        }
}

fun ExternalLinkEntity.toDto() =
    ExternalLinkDto(
        id = id.toShared(),
        provider = provider,
        kind = kind,
        externalId = externalId,
        url = url,
        title = title,
        listId = listId?.toShared(),
        taskId = taskId?.toShared(),
    )
