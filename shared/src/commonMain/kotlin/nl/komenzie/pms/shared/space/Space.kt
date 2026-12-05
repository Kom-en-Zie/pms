package nl.komenzie.pms.shared.space

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
enum class SpaceKind {
    /** The single root. Holds org-wide workflows, properties, settings and access. No lists. */
    GLOBAL,
    SPACE,
}

@Serializable
data class SpaceDto(
    val id: Uuid,
    /** Null only for the GLOBAL space. */
    val parentId: Uuid?,
    val kind: SpaceKind,
    val name: String,
    /** AsciiDoc. */
    val description: String = "",
    val color: String? = null,
    val icon: String? = null,
    val position: Double = 0.0,
    val archivedAt: Instant? = null,
    val version: Long = 0,
    /** The caller's effective level in this space (inherited levels included). */
    val myPermission: PermissionLevel? = null,
)

@Serializable
data class CreateSpaceRequest(
    val parentId: Uuid,
    val name: String,
    val description: String = "",
    val color: String? = null,
    val icon: String? = null,
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            Validators.color("color", color)
}

/** PATCH /spaces/{id}. Requires MANAGE. Absent fields stay as they are. */
@Serializable
data class UpdateSpaceRequest(
    val name: String? = null,
    val description: String? = null,
    val color: Patch<String?>? = null,
    val icon: Patch<String?>? = null,
    val archived: Boolean? = null,
    /** If set, the update fails with 409 when the space changed since this version. */
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> =
        (name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            Validators.color("color", color?.value)
}

/** POST /spaces/{id}/move. Requires MANAGE on the space and on the new parent. */
@Serializable
data class MoveSpaceRequest(
    val parentId: Uuid,
    val placement: Placement = Placement.End,
)

/** GET /spaces/{id}/settings. */
@Serializable
data class SpaceSettingsDto(
    /** Values set on this space itself. */
    val own: Map<String, JsonElement>,
    /** The value in effect for every known setting, and where it comes from. */
    val effective: List<EffectiveSettingDto>,
)

@Serializable
data class EffectiveSettingDto(
    val key: String,
    val value: JsonElement,
    /** The space that sets it, or null for the built-in default. */
    val sourceSpaceId: Uuid? = null,
)
