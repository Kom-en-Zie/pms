package nl.komenzie.pms.shared.workflow

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.api.Patch
import nl.komenzie.pms.shared.api.Placement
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

@Serializable
data class StageInput(
    val name: String,
    val category: StageCategory,
    val color: String? = null,
)

/** POST /spaces/{id}/workflows. Requires MANAGE on the space. */
@Serializable
data class CreateWorkflowRequest(
    val name: String,
    val description: String = "",
    val stages: List<StageInput>,
) {
    fun validate(): List<ValidationError> =
        Validators.requiredText("name", name, Validators.NAME_MAX_LENGTH) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH) +
            WorkflowValidation.validateStages(stages.map { it.name to it.category }) +
            stages.flatMapIndexed { i, stage -> Validators.color("stages[$i].color", stage.color) }
}

/** PATCH /workflows/{id}. Requires MANAGE on the owner space. */
@Serializable
data class UpdateWorkflowRequest(
    val name: String? = null,
    val description: String? = null,
    val archived: Boolean? = null,
    val expectedVersion: Long? = null,
) {
    fun validate(): List<ValidationError> =
        (name?.let { Validators.requiredText("name", it, Validators.NAME_MAX_LENGTH) } ?: emptyList()) +
            Validators.optionalText("description", description, Validators.DESCRIPTION_MAX_LENGTH)
}

/** POST /workflows/{id}/stages. */
@Serializable
data class CreateStageRequest(
    val name: String,
    val category: StageCategory,
    val color: String? = null,
    val placement: Placement = Placement.End,
) {
    fun validate(): List<ValidationError> = Validators.requiredText("name", name, 100) + Validators.color("color", color)
}

/** PATCH /workflows/{id}/stages/{stageId}. A stage in use can't be archived (delete it with a target instead). */
@Serializable
data class UpdateStageRequest(
    val name: String? = null,
    val category: StageCategory? = null,
    val color: Patch<String?>? = null,
    val archived: Boolean? = null,
) {
    fun validate(): List<ValidationError> =
        (name?.let { Validators.requiredText("name", it, 100) } ?: emptyList()) + Validators.color("color", color?.value)
}

/** How tasks move when their list switches workflow, or when a stage is deleted. */
object StageMapping {
    /**
     * For every stage in [from], the stage of [target] that tasks move to: the [explicit] choice if
     * given, else the first target stage of the same category, else the target's initial stage.
     */
    fun map(
        from: List<StageDto>,
        target: WorkflowDto,
        explicit: Map<Uuid, Uuid> = emptyMap(),
    ): Map<Uuid, Uuid> {
        val targetStages = target.stages.sortedBy { it.position }
        val targetIds = targetStages.mapTo(HashSet()) { it.id }
        val initial = target.initialStage ?: targetStages.first()
        return from.associate { stage ->
            val chosen = explicit[stage.id]?.takeIf { it in targetIds }
            stage.id to (chosen ?: targetStages.firstOrNull { it.category == stage.category }?.id ?: initial.id)
        }
    }
}
