package nl.komenzie.pms.shared.property

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators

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
