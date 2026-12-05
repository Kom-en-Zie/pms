package nl.komenzie.pms.shared.workflow

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.validation.ValidationError
import nl.komenzie.pms.shared.validation.Validators
import kotlin.uuid.Uuid

/** The fixed meaning behind a custom stage name. */
@Serializable
enum class StageCategory {
    NOT_STARTED,
    IN_PROGRESS,

    /** Finished. Moving a task here sets `completedAt`. */
    DONE,

    /** Closed without finishing. Also counts as closed. */
    CANCELLED,
    ;

    val isClosed: Boolean get() = this == DONE || this == CANCELLED
}

@Serializable
data class StageDto(
    val id: Uuid,
    val name: String,
    val category: StageCategory,
    val color: String? = null,
    val position: Double,
)

/**
 * An ordered set of stages, defined on a space and usable by every list in that space and below.
 * Each section or project picks one workflow.
 */
@Serializable
data class WorkflowDto(
    val id: Uuid,
    val ownerSpaceId: Uuid,
    val name: String,
    val description: String = "",
    val stages: List<StageDto>,
    val version: Long = 0,
) {
    /** The stage new tasks start in: the first NOT_STARTED stage. */
    val initialStage: StageDto? get() = stages.sortedBy { it.position }.firstOrNull { it.category == StageCategory.NOT_STARTED }
}

object WorkflowValidation {
    /** A workflow needs a stage to start in and a stage to finish in. */
    fun validateStages(stages: List<Pair<String, StageCategory>>): List<ValidationError> {
        val errors = ArrayList<ValidationError>()
        stages.forEachIndexed { i, (name, _) -> errors += Validators.requiredText("stages[$i].name", name, 100) }
        if (stages.none { it.second == StageCategory.NOT_STARTED }) errors += ValidationError("stages", "missing_not_started")
        if (stages.none { it.second == StageCategory.DONE }) errors += ValidationError("stages", "missing_done")
        if (stages.map { it.first.trim().lowercase() }.toSet().size != stages.size) errors += ValidationError("stages", "duplicate_name")
        return errors
    }
}
