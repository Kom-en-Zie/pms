package nl.komenzie.pms.space

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.common.persistence.Db
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.live.ChangePublisher
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.live.ChangeOperation
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.settings.SettingScope
import nl.komenzie.pms.shared.settings.SettingsResolver
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.shared.space.EffectiveSettingDto
import nl.komenzie.pms.shared.space.SpaceKind
import nl.komenzie.pms.shared.space.SpaceSettingsDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.workflow.WorkflowEntity
import java.time.Instant
import java.util.UUID

/** A space's settings: its own values and the ones it inherits. */
@ApplicationScoped
class SpaceSettingsService(
    private val access: AccessService,
    private val guards: Guards,
    private val changes: ChangePublisher,
    private val db: Db,
) {
    @Transactional
    fun settings(
        id: UUID,
        caller: Caller,
    ): SpaceSettingsDto {
        guards.space(id, caller, PermissionLevel.VIEW)
        val path = access.pathFromRoot(id)
        val stored = SpaceSettingEntity.list("id.spaceId in ?1", path).groupBy { it.id.spaceId!! }
        val perSpace = path.map { spaceId -> stored[spaceId].orEmpty().associate { it.id.key!! to PmsJson.parseToJsonElement(it.value) } }
        val resolver = SettingsResolver(perSpace)
        return SpaceSettingsDto(
            own = perSpace.last(),
            effective =
                SpaceSettings.all.map { key ->
                    val source = resolver.sourceIndex(key)
                    EffectiveSettingDto(
                        key = key.key,
                        value = source?.let { perSpace[it].getValue(key.key) } ?: encodeDefault(key),
                        sourceSpaceId = source?.let { path[it].toShared() },
                    )
                },
        )
    }

    /** The effective value of [key] for a space. */
    @Transactional
    fun <T> effective(
        spaceId: UUID,
        key: nl.komenzie.pms.shared.settings.SettingKey<T>,
    ): T {
        val path = access.pathFromRoot(spaceId)
        val stored = SpaceSettingEntity.list("id.spaceId in ?1 and id.key = ?2", path, key.key).associateBy { it.id.spaceId!! }
        return SettingsResolver(
            path.map { s ->
                stored[s]?.let { mapOf(key.key to PmsJson.parseToJsonElement(it.value)) } ?: emptyMap()
            },
        ).get(key)
    }

    @Transactional
    fun putSetting(
        id: UUID,
        key: String,
        value: JsonElement,
        caller: Caller,
    ): SpaceSettingsDto {
        val space = guards.space(id, caller, PermissionLevel.MANAGE)
        val setting = SpaceSettings.byKey(key) ?: throw ValidationProblem(listOf(ValidationError("key", "unknown_setting")))
        if (setting.scope == SettingScope.GLOBAL_ONLY && space.kind != SpaceKind.GLOBAL) {
            throw ValidationProblem(listOf(ValidationError("key", "global_only")))
        }
        runCatching {
            setting.decode(
                value,
            )
        }.getOrElse { throw ValidationProblem(listOf(ValidationError("value", ValidationError.INVALID_VALUE))) }
        if (setting.key == SpaceSettings.DEFAULT_WORKFLOW.key) {
            SpaceSettings.DEFAULT_WORKFLOW.decode(value)?.let { workflowId ->
                val workflow = WorkflowEntity.findById(workflowId.toJava())
                if (workflow == null || workflow.archivedAt != null || workflow.ownerSpaceId !in access.pathFromRoot(id)) {
                    throw ValidationProblem(listOf(ValidationError("value", "workflow_not_available")))
                }
            }
        }
        val entity =
            SpaceSettingEntity.findById(SpaceSettingId(id, key))
                ?: SpaceSettingEntity().also {
                    it.id = SpaceSettingId(id, key)
                    it.value = value.toString()
                    it.persist()
                }
        entity.value = value.toString()
        entity.updatedAt = Instant.now()
        entity.updatedBy = caller.userId
        db.flush()
        changes.publish(EntityType.SPACE_SETTING, id, ChangeOperation.UPDATED, id, caller.userId)
        return settings(id, caller)
    }

    @Transactional
    fun deleteSetting(
        id: UUID,
        key: String,
        caller: Caller,
    ) {
        guards.space(id, caller, PermissionLevel.MANAGE)
        if (SpaceSettingEntity.deleteById(SpaceSettingId(id, key))) {
            changes.publish(EntityType.SPACE_SETTING, id, ChangeOperation.UPDATED, id, caller.userId)
        }
    }

    private fun <T> encodeDefault(key: nl.komenzie.pms.shared.settings.SettingKey<T>): JsonElement = key.encode(key.default)
}
