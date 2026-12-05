package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import jakarta.ws.rs.core.Response
import nl.komenzie.pms.common.error.ProblemException
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.AuthenticatedSession
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.space.CreateSpaceRequest
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.space.SpaceKind
import kotlin.time.toKotlinInstant

@ApplicationScoped
class SpaceService(
    private val access: AccessService,
    private val changes: ChangePublisher,
) {
    /** Every space the user can see, with their effective level in each. */
    @Transactional
    fun visibleSpaces(session: AuthenticatedSession): List<SpaceDto> {
        val levels = access.levels(access.subjectOf(session))
        return SpaceEntity
            .listAll()
            .filter { it.id in levels }
            .sortedWith(compareBy({ it.parentId }, { it.position }, { it.name.lowercase() }))
            .map { it.toDto(levels[it.id]) }
    }

    @Transactional
    fun create(
        request: CreateSpaceRequest,
        session: AuthenticatedSession,
    ): SpaceDto {
        request.validate().throwIfAny()
        val parentId = request.parentId.toJava()
        val level = access.require(parentId, access.subjectOf(session), PermissionLevel.MANAGE)
        val siblings = SpaceEntity.list("parentId", parentId)
        val name = request.name.trim()
        if (siblings.any { it.archivedAt == null && it.name.equals(name, ignoreCase = true) }) {
            throw ProblemException(Response.Status.CONFLICT, "space.name_taken", "A space with this name already exists here")
        }
        val space =
            SpaceEntity().also {
                it.parentId = parentId
                it.kind = SpaceKind.SPACE
                it.name = name
                it.description = request.description
                it.color = request.color
                it.icon = request.icon
                it.position = (siblings.maxOfOrNull { s -> s.position } ?: 0.0) + 1.0
                it.createdBy = session.userId
                it.updatedBy = session.userId
            }
        space.persistAndFlush()
        // A new space inherits the parent's grants, so the creator's level carries over.
        val dto = space.toDto(level)
        changes.publish(
            entityType = EntityType.SPACE,
            entityId = space.id,
            operation = ChangeOperation.CREATED,
            spaceId = space.id,
            actorId = session.userId,
            data = PmsJson.encodeToJsonElement(SpaceDto.serializer(), dto.copy(myPermission = null)),
        )
        return dto
    }
}

fun SpaceEntity.toDto(myPermission: PermissionLevel?) =
    SpaceDto(
        id = id.toShared(),
        parentId = parentId?.toShared(),
        kind = kind,
        name = name,
        description = description,
        color = color,
        icon = icon,
        position = position,
        archivedAt = archivedAt?.toKotlinInstant(),
        version = version,
        myPermission = myPermission,
    )
