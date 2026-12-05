package nl.komenzie.pms.shared.link

import kotlinx.serialization.Serializable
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
