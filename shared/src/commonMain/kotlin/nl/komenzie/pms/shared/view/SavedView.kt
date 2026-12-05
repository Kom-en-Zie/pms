package nl.komenzie.pms.shared.view

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.uuid.Uuid

@Serializable
enum class ViewType { LIST, BOARD, CALENDAR, TABLE, TIMELINE }

/**
 * A saved way of looking at tasks: for a whole space or one list, private or shared.
 * `config` holds filters, sorting, grouping and visible properties; its shape is defined by the
 * client as views are built.
 */
@Serializable
data class SavedViewDto(
    val id: Uuid,
    val spaceId: Uuid? = null,
    val listId: Uuid? = null,
    /** Null: shared with everyone who can see the space or list. */
    val ownerUserId: Uuid? = null,
    val name: String,
    val type: ViewType,
    val config: JsonObject = JsonObject(emptyMap()),
    val position: Double,
    val version: Long = 0,
)

/** POST /spaces/{id}/views or /lists/{id}/views. Shared views need EDIT, private ones VIEW. */
@Serializable
data class CreateSavedViewRequest(
    val name: String,
    val type: ViewType,
    val config: JsonObject = JsonObject(emptyMap()),
    /** True: only visible to the creator. */
    val private: Boolean = false,
    val placement: Placement = Placement.End,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH)
}

/** PATCH /views/{id}. */
@Serializable
data class UpdateSavedViewRequest(
    val name: String? = null,
    val type: ViewType? = null,
    val config: JsonObject? = null,
    val placement: Placement? = null,
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> = name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()
}
