package nl.komenzie.pms.shared.list

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.property.ListPropertyDto
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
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

/**
 * POST /spaces/{id}/lists. Requires EDIT on the space.
 *
 * With [templateId], the new list copies the template's tasks (with subtasks and property values),
 * its property settings, and its workflow unless [workflowId] is given.
 */
@Serializable
data class CreateTaskListRequest(
    val kind: TaskListKind,
    val name: String,
    val description: String = "",
    val color: String? = null,
    val icon: String? = null,
    /** Null: the template's workflow, else the `workflow.default` setting of the space. */
    val workflowId: Uuid? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isTemplate: Boolean = false,
    val templateId: Uuid? = null,
    val placement: Placement = Placement.End,
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            Validators.color("color", color) +
            TaskListValidation.period(kind, startDate, endDate)
}

/** PATCH /lists/{id}. Requires EDIT. */
@Serializable
data class UpdateTaskListRequest(
    val name: String? = null,
    val description: String? = null,
    val color: Patch<String?>? = null,
    val icon: Patch<String?>? = null,
    val startDate: Patch<LocalDate?>? = null,
    val endDate: Patch<LocalDate?>? = null,
    /** Projects only. COMPLETED and CANCELLED close the project, ACTIVE reopens it. */
    val status: TaskListStatus? = null,
    val isTemplate: Boolean? = null,
    val archived: Boolean? = null,
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> =
        (name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            Validators.color("color", color?.value)
}

/** POST /lists/{id}/move. Requires EDIT on both spaces; the workflow must be usable in the new space. */
@Serializable
data class MoveTaskListRequest(
    val spaceId: Uuid,
    val placement: Placement = Placement.End,
)

/**
 * PUT /lists/{id}/workflow. Tasks move to the stage given in [stageMapping] (old stage id → new
 * stage id), else to the first stage of the same category, else to the initial stage.
 */
@Serializable
data class ChangeWorkflowRequest(
    val workflowId: Uuid,
    val stageMapping: Map<Uuid, Uuid> = emptyMap(),
)

object TaskListValidation {
    fun period(
        kind: TaskListKind,
        startDate: LocalDate?,
        endDate: LocalDate?,
    ): List<ValidationError> =
        when {
            kind == TaskListKind.SECTION && (startDate != null || endDate != null) -> {
                listOf(
                    ValidationError("startDate", "section_has_no_period"),
                )
            }

            startDate != null && endDate != null && endDate < startDate -> {
                listOf(ValidationError("endDate", "before_start"))
            }

            else -> {
                emptyList()
            }
        }
}
