package nl.komenzie.pms.shared.property

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import nl.komenzie.pms.shared.attachment.AttachmentReferences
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

/** A property as it is shown on a particular list. */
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
