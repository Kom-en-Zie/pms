package nl.komenzie.pms.app.manage.workflows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.NameDialog
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.AccentFab
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.workflow_new
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WorkflowsTab(model: WorkflowsModel) {
    val workflows by model.workflows.state.collectAsState()
    var creating by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(workflows.valueOrNull.orEmpty(), key = { it.id.toString() }) { workflow ->
                WorkflowCard(
                    workflow,
                    workflow.ownerSpaceId == model.id,
                    model,
                    Modifier.animateItem(),
                )
            }
        }
        AccentFab(
            stringResource(Res.string.workflow_new),
            PmsIcons.Add,
            onClick = { creating = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    if (creating) NameDialog(stringResource(Res.string.workflow_new), onDismiss = { creating = false }, onConfirm = model::createWorkflow)
}
