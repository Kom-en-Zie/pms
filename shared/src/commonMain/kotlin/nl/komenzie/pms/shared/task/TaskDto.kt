package nl.komenzie.pms.shared.task

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.property.PropertyValue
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
