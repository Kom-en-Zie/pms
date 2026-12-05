package nl.komenzie.pms.shared.api

import kotlin.uuid.Uuid

/** Ids of rows that the database migrations create, so code can refer to them directly. */
object WellKnownIds {
    /** The GLOBAL space at the root of the space tree. */
    val GLOBAL_SPACE: Uuid = Uuid.parse("00000000-0000-7000-8000-000000000001")

    /** The 'Standaard' workflow in the GLOBAL space. */
    val DEFAULT_WORKFLOW: Uuid = Uuid.parse("00000000-0000-7000-8000-000000000101")
}
