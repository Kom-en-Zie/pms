package nl.komenzie.pms.view

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.error.checkVersion
import nl.komenzie.pms.common.error.throwIfAny
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.asJsonObject
import nl.komenzie.pms.common.persistence.place
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.view.CreateSavedViewRequest
import nl.komenzie.pms.shared.view.SavedViewDto
import nl.komenzie.pms.shared.view.UpdateSavedViewRequest
import nl.komenzie.pms.space.Guards
import java.util.UUID

/** Where a view lives: a whole space or one list. */
sealed interface ViewScope {
    data class Space(
        val id: UUID,
    ) : ViewScope

    data class List(
        val id: UUID,
    ) : ViewScope
}

/**
 * Saved views. Shared views (no owner) are visible to everyone who can see the space or list and
 * need EDIT to change; private views are only visible to, and changeable by, their owner.
 */
@ApplicationScoped
class SavedViewService(
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    @Transactional
    fun list(
        scope: ViewScope,
        caller: Caller,
    ): List<SavedViewDto> {
        spaceOf(scope, caller, PermissionLevel.VIEW)
        return views(scope).filter { it.ownerUserId == null || it.ownerUserId == caller.userId }.sortedBy { it.position }.map { it.toDto() }
    }

    @Transactional
    fun create(
        scope: ViewScope,
        request: CreateSavedViewRequest,
        caller: Caller,
    ): SavedViewDto {
        request.validate().throwIfAny()
        val spaceId = spaceOf(scope, caller, if (request.private) PermissionLevel.VIEW else PermissionLevel.EDIT)
        val siblings = views(scope).filter { it.ownerUserId == null || it.ownerUserId == caller.userId }
        val view =
            SavedViewEntity().also {
                it.spaceId = (scope as? ViewScope.Space)?.id
                it.listId = (scope as? ViewScope.List)?.id
                it.ownerUserId = if (request.private) caller.userId else null
                it.name = request.name.trim()
                it.type = request.type
                it.config = request.config.toString()
                it.position = place(siblings, request.placement, { v -> v.id }, { v -> v.position }, { v, p -> v.position = p }).first
                it.createdBy = caller.userId
                it.updatedBy = caller.userId
            }
        view.persist()
        db.flush()
        return publish(view, spaceId, ChangeOperation.CREATED, caller)
    }

    @Transactional
    fun update(
        id: UUID,
        request: UpdateSavedViewRequest,
        caller: Caller,
    ): SavedViewDto {
        request.validate().throwIfAny()
        val (view, spaceId) = loadForChange(id, caller)
        checkVersion(view.version, request.expectedVersion)
        request.name?.let { view.name = it.trim() }
        request.type?.let { view.type = it }
        request.config?.let { view.config = it.toString() }
        request.placement?.let { placement ->
            val siblings = views(scopeOf(view)).filter { it.id != id && (it.ownerUserId == null || it.ownerUserId == caller.userId) }
            view.position = place(siblings, placement, { it.id }, { it.position }, { v, p -> v.position = p }).first
        }
        view.updatedBy = caller.userId
        db.flush()
        return publish(view, spaceId, ChangeOperation.UPDATED, caller)
    }

    @Transactional
    fun delete(
        id: UUID,
        caller: Caller,
    ) {
        val (view, spaceId) = loadForChange(id, caller)
        view.delete()
        db.flush()
        changes.publish(EntityType.SAVED_VIEW, id, ChangeOperation.DELETED, spaceId, caller.userId, audienceUserId = view.ownerUserId)
    }

    private fun loadForChange(
        id: UUID,
        caller: Caller,
    ): Pair<SavedViewEntity, UUID> {
        val view = SavedViewEntity.findById(id) ?: throw NotFoundProblem("view.not_found")
        if (view.ownerUserId != null && view.ownerUserId != caller.userId) throw NotFoundProblem("view.not_found")
        val spaceId = spaceOf(scopeOf(view), caller, if (view.ownerUserId != null) PermissionLevel.VIEW else PermissionLevel.EDIT)
        return view to spaceId
    }

    private fun views(scope: ViewScope): List<SavedViewEntity> =
        when (scope) {
            is ViewScope.Space -> SavedViewEntity.list("spaceId", scope.id)
            is ViewScope.List -> SavedViewEntity.list("listId", scope.id)
        }

    private fun scopeOf(view: SavedViewEntity): ViewScope = view.spaceId?.let { ViewScope.Space(it) } ?: ViewScope.List(view.listId!!)

    private fun spaceOf(
        scope: ViewScope,
        caller: Caller,
        level: PermissionLevel,
    ): UUID =
        when (scope) {
            is ViewScope.Space -> guards.space(scope.id, caller, level).id
            is ViewScope.List -> guards.list(scope.id, caller, level).spaceId
        }

    private fun publish(
        view: SavedViewEntity,
        spaceId: UUID,
        operation: ChangeOperation,
        caller: Caller,
    ): SavedViewDto {
        val dto = view.toDto()
        changes.publish(
            EntityType.SAVED_VIEW,
            view.id,
            operation,
            spaceId,
            caller.userId,
            PmsJson.encodeToJsonElement(SavedViewDto.serializer(), dto),
            audienceUserId = view.ownerUserId,
        )
        return dto
    }
}

fun SavedViewEntity.toDto() =
    SavedViewDto(
        id = id.toShared(),
        spaceId = spaceId?.toShared(),
        listId = listId?.toShared(),
        ownerUserId = ownerUserId?.toShared(),
        name = name,
        type = type,
        config = config.asJsonObject(),
        position = position,
        version = version,
    )
