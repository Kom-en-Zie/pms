package nl.komenzie.pms.shared.task

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.uuid.Uuid

/** POST /lists/{id}/tasks. Requires EDIT. */
@Serializable
data class CreateTaskRequest(
    val title: String,
    val description: String = "",
    /** Makes it a subtask; the parent must be in the same list. */
    val parentTaskId: Uuid? = null,
    /** Null: the workflow's initial stage. */
    val stageId: Uuid? = null,
    val priority: TaskPriority? = null,
    val startDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val assigneeIds: List<Uuid> = emptyList(),
    val properties: Map<Uuid, PropertyValue> = emptyMap(),
    val placement: Placement = Placement.End,
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("title", title, TaskValidation.TITLE_MAX_LENGTH) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            TaskValidation.times(startDate, startTime, dueDate, dueTime)
}

/** PATCH /tasks/{id}. Requires EDIT. Stage, assignees, properties and place have their own endpoints. */
@Serializable
data class UpdateTaskRequest(
    val title: String? = null,
    val description: String? = null,
    val priority: Patch<TaskPriority?>? = null,
    val startDate: Patch<LocalDate?>? = null,
    val startTime: Patch<LocalTime?>? = null,
    val dueDate: Patch<LocalDate?>? = null,
    val dueTime: Patch<LocalTime?>? = null,
    val recurrenceRule: Patch<String?>? = null,
    val archived: Boolean? = null,
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> =
        (title?.let { Validators.requiredText("title", it, TaskValidation.TITLE_MAX_LENGTH) } ?: emptyList()) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            Validators.optionalText("recurrenceRule", recurrenceRule?.value, 500)
}

/**
 * POST /tasks/{id}/move. Moves the task (and its subtasks) to another list, parent and/or stage, and
 * places it among its siblings. Stages are remapped when the new list has another workflow. A task
 * has one position among its siblings, shared by every view of them (list, board, Mijn werk).
 */
@Serializable
data class MoveTaskRequest(
    /** Null: stay in the current list. */
    val listId: Uuid? = null,
    /** Absent: keep the parent (if it stays valid). `{"value": null}`: make it a top-level task. */
    val parentTaskId: Patch<Uuid?>? = null,
    /** Null: keep the stage (remapped when the workflow changes). Else a stage of the (new) list's workflow. */
    val stageId: Uuid? = null,
    /** Null: keep the position among the same siblings, or go last among new ones. */
    val placement: Placement? = null,
)

/** PUT /tasks/{id}/stage. */
@Serializable
data class ChangeStageRequest(
    val stageId: Uuid,
)
