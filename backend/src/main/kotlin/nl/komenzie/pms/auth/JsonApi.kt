package nl.komenzie.pms.auth

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

/** A JSON:API resource object (`{"type", "id", "attributes", "relationships"}`). */
data class JsonApiResource(
    val type: String,
    val id: String,
    val attributes: JsonObject,
    val relationships: JsonObject,
) {
    fun string(name: String): String? = (attributes[name] as? JsonPrimitive)?.contentOrNull

    fun boolean(name: String): Boolean? = (attributes[name] as? JsonPrimitive)?.booleanOrNull

    /** The id of a to-one relationship. */
    fun relatedId(name: String): String? =
        ((relationships[name] as? JsonObject)?.get("data") as? JsonObject)?.get("id")?.let { (it as? JsonPrimitive)?.contentOrNull }
}

/** All pages of a JSON:API collection, plus everything that was `include`d. */
data class JsonApiCollection(
    val data: List<JsonApiResource>,
    val included: List<JsonApiResource>,
) {
    fun includedById(type: String): Map<String, JsonApiResource> = included.filter { it.type == type }.associateBy { it.id }
}

object JsonApi {
    fun resources(element: JsonElement?): List<JsonApiResource> =
        when (element) {
            is JsonArray -> element.map { resource(it.jsonObject) }
            is JsonObject -> listOf(resource(element))
            else -> emptyList()
        }

    fun resource(obj: JsonObject) =
        JsonApiResource(
            type = (obj["type"] as JsonPrimitive).content,
            id = (obj["id"] as JsonPrimitive).content,
            attributes = obj["attributes"] as? JsonObject ?: JsonObject(emptyMap()),
            relationships = obj["relationships"] as? JsonObject ?: JsonObject(emptyMap()),
        )
}
