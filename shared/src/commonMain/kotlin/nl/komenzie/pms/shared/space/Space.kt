package nl.komenzie.pms.shared.space

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.access.PermissionLevel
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
