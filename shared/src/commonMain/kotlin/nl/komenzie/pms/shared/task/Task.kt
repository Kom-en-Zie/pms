package nl.komenzie.pms.shared.task

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import nl.komenzie.pms.shared.workflow.StageDto
import kotlin.time.Instant
import kotlin.uuid.Uuid

@Serializable
enum class TaskPriority { URGENT, HIGH, NORMAL, LOW }

@Serializable
data class TaskDto(
    val id: Uuid,
    /** Human-friendly number, shown as `#123`. Unique across PMS. */
    val number: Long,
    val listId: Uuid,
    /** Set for subtasks. A subtask is always in the same list as its parent. */
    val parentTaskId: Uuid? = null,
    val stageId: Uuid,
    val title: String,
    /** AsciiDoc. */
    val description: String = "",
    val priority: TaskPriority? = null,
    /** Dates and times are wall-clock values in the organisation's time zone. */
    val startDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val position: Double,
    val assigneeIds: List<Uuid> = emptyList(),
    val watcherIds: List<Uuid> = emptyList(),
    /** Property values by property definition id. */
    val properties: Map<Uuid, PropertyValue> = emptyMap(),
    val subtaskCount: Int = 0,
    val completedAt: Instant? = null,
    val completedBy: Uuid? = null,
    val recurrenceRule: String? = null,
    val archivedAt: Instant? = null,
    val createdAt: Instant,
    val createdBy: Uuid? = null,
    val updatedAt: Instant,
    val version: Long = 0,
)

@Serializable
enum class TaskRelationType {
    /** `from` must be finished before `to` can start. */
    BLOCKS,
    RELATES_TO,
    DUPLICATES,
}

@Serializable
data class TaskRelationDto(
    val id: Uuid,
    val fromTaskId: Uuid,
    val toTaskId: Uuid,
    val type: TaskRelationType,
)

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
 * POST /tasks/{id}/move. Moves the task (and its subtasks) to another list and/or parent, and
 * places it among its new siblings. Stages are remapped when the new list has another workflow.
 */
@Serializable
data class MoveTaskRequest(
    /** Null: stay in the current list. */
    val listId: Uuid? = null,
    /** Absent: keep the parent (if it stays valid). `{"value": null}`: make it a top-level task. */
    val parentTaskId: Patch<Uuid?>? = null,
    val placement: Placement = Placement.End,
)

/** PUT /tasks/{id}/stage. */
@Serializable
data class ChangeStageRequest(
    val stageId: Uuid,
)

/** POST /tasks/{id}/relations. */
@Serializable
data class CreateRelationRequest(
    val toTaskId: Uuid,
    val type: TaskRelationType,
)

object TaskValidation {
    const val TITLE_MAX_LENGTH = 500

    fun times(
        startDate: LocalDate?,
        startTime: LocalTime?,
        dueDate: LocalDate?,
        dueTime: LocalTime?,
    ): List<ValidationError> =
        buildList {
            if (startTime != null && startDate == null) add(ValidationError("startTime", "requires_date"))
            if (dueTime != null && dueDate == null) add(ValidationError("dueTime", "requires_date"))
            if (startDate != null && dueDate != null && dueDate < startDate) add(ValidationError("dueDate", "before_start"))
        }
}

/** A task assigned to the caller, with where it lives (`GET /me/tasks`). */
@Serializable
data class MyTaskDto(
    val task: TaskDto,
    val listName: String,
    val spaceId: Uuid,
    val spaceName: String,
    val stage: StageDto,
    /** All stages of the list's workflow, so the task can be moved without another request. */
    val stages: List<StageDto> = emptyList(),
)
