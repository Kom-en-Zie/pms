package nl.komenzie.pms.view

import java.util.UUID

/** Where a view lives: a whole space or one list. */
sealed interface ViewScope {
    data class Space(
        val id: UUID,
    ) : ViewScope

    data class List(
        val id: UUID,
    ) : ViewScope
}
