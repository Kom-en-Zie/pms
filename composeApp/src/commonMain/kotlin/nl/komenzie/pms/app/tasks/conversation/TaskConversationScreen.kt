package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.app.tasks.rememberTaskPermission
import kotlin.uuid.Uuid

/** A task's conversation as a screen of its own, on narrow screens. */
@Composable
fun TaskConversationScreen(id: Uuid) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { TaskModel(graph, id, it) }
    ConversationPane(
        model,
        rememberTaskPermission(model),
        onBack = graph.navigator::back,
        background = PmsTheme.colors.background,
        modifier = Modifier.fillMaxSize(),
    )
}
