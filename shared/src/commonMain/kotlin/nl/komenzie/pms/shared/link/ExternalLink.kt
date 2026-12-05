package nl.komenzie.pms.shared.link

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.uuid.Uuid

@Serializable
enum class ExternalLinkProvider { PLANNING_CENTER, WEB }

/** A list or task linked to something outside PMS (e.g. a Planning Center Services plan). */
@Serializable
data class ExternalLinkDto(
    val id: Uuid,
    val provider: ExternalLinkProvider,
    /** e.g. 'SERVICES_PLAN', 'CALENDAR_EVENT', 'WEBSITE'. */
    val kind: String,
    val externalId: String? = null,
    val url: String? = null,
    val title: String? = null,
    val listId: Uuid? = null,
    val taskId: Uuid? = null,
)

/** POST /lists/{id}/links or /tasks/{id}/links. Requires EDIT. */
@Serializable
data class CreateExternalLinkRequest(
    val provider: ExternalLinkProvider,
    val kind: String,
    val externalId: String? = null,
    val url: String? = null,
    val title: String? = null,
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("kind", kind, 50) +
            Validators.optionalText("externalId", externalId, 200) +
            Validators.optionalText("title", title, Validators.NAME_MAX_LENGTH) +
            when {
                externalId == null && url == null -> listOf(ValidationError("url", ValidationError.REQUIRED))

                url != null &&
                    !(
                        url.startsWith(
                            "https://",
                        ) || url.startsWith("http://")
                    )
                -> listOf(ValidationError("url", ValidationError.INVALID_FORMAT))

                else -> emptyList()
            }
}
