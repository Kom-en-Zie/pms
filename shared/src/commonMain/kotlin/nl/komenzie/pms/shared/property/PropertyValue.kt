package nl.komenzie.pms.shared.property

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import kotlin.uuid.Uuid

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
