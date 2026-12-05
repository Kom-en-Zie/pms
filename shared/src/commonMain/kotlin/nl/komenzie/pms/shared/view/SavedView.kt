package nl.komenzie.pms.shared.view

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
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
