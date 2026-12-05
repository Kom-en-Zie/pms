package nl.komenzie.pms.shared.property

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators

/**
 * Checks a value against its definition. The backend also checks that referenced users and
 * attachments exist.
 */
object PropertyValueValidation {
    const val TEXT_MAX_LENGTH = 10_000
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val PHONE = Regex("^[0-9+() .-]{3,50}$")

    fun validate(
        definition: PropertyDefinitionDto,
        value: PropertyValue,
        field: String = "value",
    ): List<ValidationError> {
        if (value.propertyType != definition.type) return listOf(ValidationError(field, "type_mismatch"))
        val options = definition.options.mapTo(HashSet()) { it.id }
        val maxItems = (definition.config["maxItems"] as? JsonPrimitive)?.intOrNull

        fun error(code: String) = listOf(ValidationError(field, code))

        fun tooMany(count: Int) = maxItems != null && count > maxItems
        return when (value) {
            is PropertyValue.Text -> {
                if (value.text.length > TEXT_MAX_LENGTH) error(ValidationError.TOO_LONG) else emptyList()
            }

            is PropertyValue.RichText -> {
                Validators.optionalText(field, value.asciidoc, Validators.DESCRIPTION_MAX_LENGTH)
            }

            is PropertyValue.Number -> {
                if (value.number.isNaN() ||
                    value.number.isInfinite()
                ) {
                    error(ValidationError.INVALID_VALUE)
                } else {
                    emptyList()
                }
            }

            is PropertyValue.Select -> {
                if (value.optionId !in options) error("unknown_option") else emptyList()
            }

            is PropertyValue.MultiSelect -> {
                when {
                    value.optionIds.any { it !in options } -> error("unknown_option")
                    value.optionIds.toSet().size != value.optionIds.size -> error("duplicate")
                    tooMany(value.optionIds.size) -> error("too_many")
                    else -> emptyList()
                }
            }

            is PropertyValue.Users -> {
                if (tooMany(value.userIds.size)) error("too_many") else emptyList()
            }

            is PropertyValue.Attachments -> {
                if (tooMany(value.attachmentIds.size)) error("too_many") else emptyList()
            }

            is PropertyValue.Url -> {
                if (value.url.length > 2000 || !(value.url.startsWith("https://") || value.url.startsWith("http://"))) {
                    error(ValidationError.INVALID_FORMAT)
                } else {
                    emptyList()
                }
            }

            is PropertyValue.Email -> {
                if (!EMAIL.matches(value.email)) error(ValidationError.INVALID_FORMAT) else emptyList()
            }

            is PropertyValue.Phone -> {
                if (!PHONE.matches(value.phone)) error(ValidationError.INVALID_FORMAT) else emptyList()
            }

            is PropertyValue.Checkbox, is PropertyValue.Date, is PropertyValue.DateTime -> {
                emptyList()
            }
        }
    }
}
