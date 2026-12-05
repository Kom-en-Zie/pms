package nl.komenzie.pms.shared.list

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.property.ListPropertyDto
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
enum class TaskListKind {
    /** A permanent category (e.g. 'Reparaties'). Not bound to a period, never completed. */
    SECTION,

    /** Work that ends: an event (known period) or an open-ended job (e.g. a renovation). */
    PROJECT,
}

@Serializable
enum class TaskListStatus {
    ACTIVE,
    ON_HOLD,
    COMPLETED,
    CANCELLED,
    ;

    val isClosed: Boolean get() = this == COMPLETED || this == CANCELLED
}

/** A section or project ("list") in a space. */
@Serializable
data class TaskListDto(
    val id: Uuid,
    val spaceId: Uuid,
    val kind: TaskListKind,
    val name: String,
    /** AsciiDoc. */
    val description: String = "",
    val color: String? = null,
    val icon: String? = null,
    val workflowId: Uuid,
    val position: Double,
    /** Projects only; either or both may be unknown. */
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val status: TaskListStatus = TaskListStatus.ACTIVE,
    val closedAt: Instant? = null,
    val isTemplate: Boolean = false,
    val templateId: Uuid? = null,
    val properties: List<ListPropertyDto> = emptyList(),
    val archivedAt: Instant? = null,
    val version: Long = 0,
)
