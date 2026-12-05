package nl.komenzie.pms.shared.property

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.uuid.Uuid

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
