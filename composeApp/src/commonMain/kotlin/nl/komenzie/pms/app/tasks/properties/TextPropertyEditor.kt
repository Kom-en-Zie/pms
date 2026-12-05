package nl.komenzie.pms.app.tasks.properties

import androidx.compose.runtime.Composable
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.PropertyValue

/** Text, URL, e-mail, phone and number values: plain text, checked and converted on save. */
@Composable
internal fun TextPropertyEditor(
    type: PropertyType,
    value: PropertyValue?,
    canEdit: Boolean,
    onChange: (PropertyValue?) -> Unit,
) {
    val current =
        when (value) {
            is PropertyValue.Text -> value.text
            is PropertyValue.Url -> value.url
            is PropertyValue.Email -> value.email
            is PropertyValue.Phone -> value.phone
            is PropertyValue.Number -> value.number.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }
            else -> ""
        }
    InlineTextValue(current, canEdit) { text ->
        if (text.isBlank()) {
            onChange(null)
        } else {
            parseTextValue(type, text)?.let(onChange)
        }
    }
}

/** The typed value for [text], or null when it isn't valid (a number that isn't one). */
private fun parseTextValue(
    type: PropertyType,
    text: String,
): PropertyValue? =
    when (type) {
        PropertyType.URL -> PropertyValue.Url(if (text.startsWith("http")) text else "https://$text")
        PropertyType.EMAIL -> PropertyValue.Email(text)
        PropertyType.PHONE -> PropertyValue.Phone(text)
        PropertyType.NUMBER -> text.replace(',', '.').toDoubleOrNull()?.let { PropertyValue.Number(it) }
        else -> PropertyValue.Text(text)
    }
