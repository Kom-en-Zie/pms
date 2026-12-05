package nl.komenzie.pms.shared.validation

import kotlinx.serialization.Serializable

/**
 * A single rule violation. `code` is stable and language-neutral; the client maps it to a
 * (Dutch) string resource, the backend returns it inside RFC 9457 problem details.
 */
@Serializable
data class ValidationError(
    val field: String,
    val code: String,
) {
    companion object {
        const val REQUIRED = "required"
        const val TOO_LONG = "too_long"
        const val INVALID_FORMAT = "invalid_format"
        const val INVALID_VALUE = "invalid_value"
    }
}

/** Small building blocks for the per-feature validators. The backend is always the authority. */
object Validators {
    const val NAME_MAX_LENGTH = 200
    const val DESCRIPTION_MAX_LENGTH = 100_000

    private val COLOR = Regex("^#[0-9A-Fa-f]{6}$")

    fun requiredText(
        field: String,
        value: String,
        maxLength: Int,
    ): List<ValidationError> =
        when {
            value.isBlank() -> listOf(ValidationError(field, ValidationError.REQUIRED))
            value.trim().length > maxLength -> listOf(ValidationError(field, ValidationError.TOO_LONG))
            else -> emptyList()
        }

    fun optionalText(
        field: String,
        value: String?,
        maxLength: Int,
    ): List<ValidationError> =
        if (value != null && value.length > maxLength) {
            listOf(ValidationError(field, ValidationError.TOO_LONG))
        } else {
            emptyList()
        }

    fun color(
        field: String,
        value: String?,
    ): List<ValidationError> =
        if (value != null && !COLOR.matches(value)) {
            listOf(ValidationError(field, ValidationError.INVALID_FORMAT))
        } else {
            emptyList()
        }
}
