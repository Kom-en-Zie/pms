package nl.komenzie.pms.shared.api

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.validation.ValidationError

/** RFC 9457 problem details, the body of every error response (`application/problem+json`). */
@Serializable
data class ProblemDetails(
    val type: String = "about:blank",
    val title: String,
    val status: Int,
    val detail: String? = null,
    /** Stable, language-neutral code the client can map to a message (e.g. `space.not_found`). */
    val code: String? = null,
    val errors: List<ValidationError> = emptyList(),
)
