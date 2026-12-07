package nl.komenzie.pms.shared.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/**
 * A change to a field that may be empty, in a PATCH request.
 *
 * PATCH requests use two conventions:
 * - a field that can't be empty is `T? = null`: absent means "leave as is";
 * - a field that can be empty is `Patch<T?>? = null`: absent means "leave as is",
 *   `{"value": null}` clears it and `{"value": x}` sets it.
 */
@Serializable
data class Patch<T>(
    val value: T,
)

/** Where to put an item among its siblings. The server turns it into a `position`. */
@Serializable
sealed interface Placement {
    @Serializable
    @SerialName("START")
    data object Start : Placement

    @Serializable
    @SerialName("END")
    data object End : Placement

    /** Directly after the sibling with this id. */
    @Serializable
    @SerialName("AFTER")
    data class After(
        val id: Uuid,
    ) : Placement

    /** Directly before the sibling with this id. */
    @Serializable
    @SerialName("BEFORE")
    data class Before(
        val id: Uuid,
    ) : Placement
}

@Serializable
data class MoveRequest(
    val placement: Placement,
)
