package nl.komenzie.pms.app.tasks

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.foundation.VerticalDivider
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.tasks.conversation.ConversationPane
import nl.komenzie.pms.app.tasks.conversation.conversationTransition
import kotlin.uuid.Uuid

/** From this width the conversation (comments and history) is shown beside the task, at the right. */
val ConversationBesideMinWidth = 800.dp

/**
 * A task with its conversation: side by side when there is room. Otherwise a footer opens the
 * conversation over the task: within the pane beside a list, or as a screen of its own.
 */
@Composable
fun TaskScreen(
    id: Uuid,
    inPane: Boolean,
) {
    val graph = LocalGraph.current
    val model = rememberModel(id) { TaskModel(graph, id, it) }
    val permission = rememberTaskPermission(model)
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        when {
            maxWidth >= ConversationBesideMinWidth -> {
                Row(Modifier.fillMaxSize()) {
                    TaskDetails(model, permission, inPane, onOpenConversation = null, Modifier.weight(1f))
                    VerticalDivider()
                    ConversationPane(
                        model,
                        permission,
                        onBack = null,
                        background = if (inPane) PmsTheme.colors.backgroundSunken else PmsTheme.colors.background,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            inPane -> {
                var open by remember(id) { mutableStateOf(false) }
                AnimatedContent(open, transitionSpec = { conversationTransition(opening = targetState) }) { showConversation ->
                    if (showConversation) {
                        ConversationPane(
                            model,
                            permission,
                            onBack = { open = false },
                            background = PmsTheme.colors.backgroundSunken,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        TaskDetails(model, permission, inPane = true, onOpenConversation = { open = true }, Modifier.fillMaxSize())
                    }
                }
            }

            else -> {
                TaskDetails(model, permission, inPane = false, onOpenConversation = { graph.navigator.push(Route.TaskComments(id)) })
            }
        }
    }
}
