package nl.komenzie.pms.shared.access

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

/** Who a grant is for. */
@Serializable
sealed interface Principal {
    /** One user. */
    @Serializable
    @SerialName("USER")
    data class User(
        val userId: Uuid,
    ) : Principal

    /** Every member of a directory group (e.g. a Planning Center team or team position). */
    @Serializable
    @SerialName("GROUP")
    data class Group(
        val groupId: Uuid,
    ) : Principal

    /** Everyone who can log in. */
    @Serializable
    @SerialName("ALL_USERS")
    data object AllUsers : Principal
}

/** Stored values of `space_grant.principal_type`. */
enum class PrincipalType { USER, GROUP, ALL_USERS }
