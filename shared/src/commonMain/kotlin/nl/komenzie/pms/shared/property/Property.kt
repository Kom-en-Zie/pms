package nl.komenzie.pms.shared.property

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.uuid.Uuid

@Serializable
enum class PropertyType {
    TEXT,

    /** AsciiDoc, may reference attachments. */
    RICH_TEXT,
    NUMBER,
    CHECKBOX,
    DATE,

    /** Wall-clock date and time in the organisation's time zone (`general.time_zone`). */
    DATE_TIME,
    SELECT,
    MULTI_SELECT,
    USERS,
    URL,
    EMAIL,
    PHONE,
    ATTACHMENTS,
}

@Serializable
data class PropertyOptionDto(
    val id: Uuid,
    val label: String,
    val color: String? = null,
    val position: Double,
)

/** A custom field, defined on a space and available in that space and every space below it. */
@Serializable
data class PropertyDefinitionDto(
    val id: Uuid,
    val ownerSpaceId: Uuid,
    val name: String,
    val description: String = "",
    val type: PropertyType,
    /** Type-specific options, e.g. `{"unit": "EUR", "decimals": 2}` or `{"maxItems": 1}`. */
    val config: JsonObject = JsonObject(emptyMap()),
    /** True: on every list in the owner space and below. False: lists opt in. */
    val appliesToAllLists: Boolean,
    val options: List<PropertyOptionDto> = emptyList(),
    val position: Double,
    /** Set when archived: hidden from lists, values kept. */
    val archivedAt: kotlin.time.Instant? = null,
    val version: Long = 0,
)

/** How one list uses one property (`list_property`). */
@Serializable
data class ListPropertyDto(
    val propertyId: Uuid,
    /** False hides a property that would otherwise apply to all lists. */
    val enabled: Boolean = true,
    val required: Boolean = false,
    /** Null: use the definition's position. */
    val position: Double? = null,
)

/** A property as it is shown on a particular list (`GET /lists/{id}/properties`). */
@Serializable
data class EffectiveProperty(
    val definition: PropertyDefinitionDto,
    val required: Boolean,
    val position: Double,
)

object EffectiveProperties {
    /**
     * The properties a list shows, in order.
     *
     * @param available definitions owned by the list's space or one of its ancestors
     * @param listSettings the list's own `list_property` rows
     */
    fun forList(
        available: Collection<PropertyDefinitionDto>,
        listSettings: Collection<ListPropertyDto>,
    ): List<EffectiveProperty> {
        val settingsById = listSettings.associateBy { it.propertyId }
        return available
            .mapNotNull { definition ->
                val setting = settingsById[definition.id]
                val shown = setting?.enabled ?: definition.appliesToAllLists
                if (!shown) return@mapNotNull null
                EffectiveProperty(definition, setting?.required ?: false, setting?.position ?: definition.position)
            }.sortedWith(compareBy({ it.position }, { it.definition.name }))
    }
}

/**
 * The value of a property on a task. Stored as-is (with its `type` tag) in
 * `task_property_value.value`, so the stored JSON is self-describing.
 */
@Serializable
sealed interface PropertyValue {
    val propertyType: PropertyType

    /** Attachments this value points to; they show up in the task's attachments section. */
    fun referencedAttachmentIds(): Set<Uuid> = emptySet()

    @Serializable
    @SerialName("TEXT")
    data class Text(
        val text: String,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.TEXT
    }

    @Serializable
    @SerialName("RICH_TEXT")
    data class RichText(
        val asciidoc: String,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.RICH_TEXT

        override fun referencedAttachmentIds() = AttachmentReferences.extract(asciidoc)
    }

    @Serializable
    @SerialName("NUMBER")
    data class Number(
        val number: Double,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.NUMBER
    }

    @Serializable
    @SerialName("CHECKBOX")
    data class Checkbox(
        val checked: Boolean,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.CHECKBOX
    }

    @Serializable
    @SerialName("DATE")
    data class Date(
        val date: LocalDate,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.DATE
    }

    @Serializable
    @SerialName("DATE_TIME")
    data class DateTime(
        val dateTime: LocalDateTime,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.DATE_TIME
    }

    @Serializable
    @SerialName("SELECT")
    data class Select(
        val optionId: Uuid,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.SELECT
    }

    @Serializable
    @SerialName("MULTI_SELECT")
    data class MultiSelect(
        val optionIds: List<Uuid>,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.MULTI_SELECT
    }

    @Serializable
    @SerialName("USERS")
    data class Users(
        val userIds: List<Uuid>,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.USERS
    }

    @Serializable
    @SerialName("URL")
    data class Url(
        val url: String,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.URL
    }

    @Serializable
    @SerialName("EMAIL")
    data class Email(
        val email: String,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.EMAIL
    }

    @Serializable
    @SerialName("PHONE")
    data class Phone(
        val phone: String,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.PHONE
    }

    @Serializable
    @SerialName("ATTACHMENTS")
    data class Attachments(
        val attachmentIds: List<Uuid>,
    ) : PropertyValue {
        override val propertyType get() = PropertyType.ATTACHMENTS

        override fun referencedAttachmentIds() = attachmentIds.toSet()
    }
}

@Serializable
data class OptionInput(
    val label: String,
    val color: String? = null,
)

/** POST /spaces/{id}/properties. Requires MANAGE on the space. */
@Serializable
data class CreatePropertyRequest(
    val name: String,
    val description: String = "",
    val type: PropertyType,
    val config: JsonObject = JsonObject(emptyMap()),
    val appliesToAllLists: Boolean = false,
    /** For SELECT and MULTI_SELECT. */
    val options: List<OptionInput> = emptyList(),
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            options.flatMapIndexed { i, option ->
                Validators.requiredText("options[$i].label", option.label, 100) + Validators.color("options[$i].color", option.color)
            } +
            if (options.isNotEmpty() && type != PropertyType.SELECT && type != PropertyType.MULTI_SELECT) {
                listOf(ValidationError("options", "options_not_allowed"))
            } else {
                emptyList()
            }
}

/** PATCH /properties/{id}. The type can't change. */
@Serializable
data class UpdatePropertyRequest(
    val name: String? = null,
    val description: String? = null,
    val config: JsonObject? = null,
    val appliesToAllLists: Boolean? = null,
    val archived: Boolean? = null,
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> =
        (name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH)
}

/** POST /properties/{id}/options. */
@Serializable
data class CreateOptionRequest(
    val label: String,
    val color: String? = null,
    val placement: Placement = Placement.End,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("label", label, 100) + Validators.color("color", color)
}

/** PATCH /properties/{id}/options/{optionId}. */
@Serializable
data class UpdateOptionRequest(
    val label: String? = null,
    val color: Patch<String?>? = null,
    val archived: Boolean? = null,
) {
    fun validate(): List<ValidationError> =
        (label?.let { Validators.requiredText("label", it, 100) } ?: emptyList()) + Validators.color("color", color?.value)
}

/** PUT /lists/{id}/properties/{propertyId}: how this list uses the property. */
@Serializable
data class UpdateListPropertyRequest(
    val enabled: Boolean = true,
    val required: Boolean = false,
    val position: Double? = null,
)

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
