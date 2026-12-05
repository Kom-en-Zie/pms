package nl.komenzie.pms.app.manage.workflows

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.MoveRequest
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.workflow.CreateStageRequest
import nl.komenzie.pms.shared.workflow.CreateWorkflowRequest
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.StageInput
import nl.komenzie.pms.shared.workflow.UpdateStageRequest
import nl.komenzie.pms.shared.workflow.UpdateWorkflowRequest
import nl.komenzie.pms.shared.workflow.WorkflowDto
import kotlin.uuid.Uuid

/** The workflows a space defines, with their stages. */
internal class WorkflowsModel(
    val graph: AppGraph,
    val id: Uuid,
    scope: CoroutineScope,
) {
    private val api = graph.api
    val workflows = Resource(graph, scope, "workflows:$id") { api.get<List<WorkflowDto>>(ApiPaths.spaceWorkflows(id)) }

    init {
        scope.launch { graph.changes(EntityType.WORKFLOW).collect { workflows.refresh() } }
    }

    private fun saveWorkflow(block: suspend () -> WorkflowDto) =
        graph.launchAttempt {
            val updated = block()
            workflows.update { all ->
                if (all.any { it.id == updated.id }) {
                    all.map {
                        if (it.id ==
                            updated.id
                        ) {
                            updated
                        } else {
                            it
                        }
                    }
                } else {
                    all + updated
                }
            }
        }

    fun createWorkflow(name: String) =
        saveWorkflow {
            api.post<CreateWorkflowRequest, WorkflowDto>(
                ApiPaths.spaceWorkflows(id),
                CreateWorkflowRequest(
                    name,
                    stages =
                        listOf(
                            StageInput("Te doen", StageCategory.NOT_STARTED),
                            StageInput("Bezig", StageCategory.IN_PROGRESS),
                            StageInput("Klaar", StageCategory.DONE),
                        ),
                ),
            )
        }

    fun renameWorkflow(
        workflow: WorkflowDto,
        name: String,
    ) = saveWorkflow { api.patch(ApiPaths.workflow(workflow.id), UpdateWorkflowRequest(name = name)) }

    fun addStage(
        workflow: WorkflowDto,
        name: String,
    ) = saveWorkflow { api.post(ApiPaths.workflowStages(workflow.id), CreateStageRequest(name, StageCategory.IN_PROGRESS)) }

    fun updateStage(
        workflow: WorkflowDto,
        stage: StageDto,
        request: UpdateStageRequest,
    ) = saveWorkflow { api.patch(ApiPaths.workflowStage(workflow.id, stage.id), request) }

    fun moveStage(
        workflow: WorkflowDto,
        stage: StageDto,
        up: Boolean,
    ) {
        val sorted = workflow.stages.sortedBy { it.position }
        val index = sorted.indexOf(stage)
        val placement =
            when {
                up && index <= 1 -> Placement.Start
                up -> Placement.After(sorted[index - 2].id)
                index >= sorted.size - 1 -> return
                else -> Placement.After(sorted[index + 1].id)
            }
        if (up && index == 0) return
        saveWorkflow { api.post(ApiPaths.workflowStageMove(workflow.id, stage.id), MoveRequest(placement)) }
    }

    fun deleteStage(
        workflow: WorkflowDto,
        stage: StageDto,
        moveTo: StageDto,
    ) = saveWorkflow { api.deleteWithResult(ApiPaths.workflowStage(workflow.id, stage.id) + "?moveTasksTo=${moveTo.id}") }
}
