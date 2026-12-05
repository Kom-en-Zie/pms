package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.layout.PmsTopBar
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_comments
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.access.PermissionLevel
import org.jetbrains.compose.resources.stringResource

/**
 * The conversation under a header with the task's title. With [onBack] it has a back arrow: when
 * it is shown instead of the task rather than beside it.
 */
@Composable
internal fun ConversationPane(
    model: TaskModel,
    permission: PermissionLevel?,
    onBack: (() -> Unit)?,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val task by model.task.state.collectAsState()
    Column(modifier.background(background)) {
        PmsTopBar(stringResource(Res.string.task_comments), onBack = onBack, subtitle = task.valueOrNull?.title ?: "")
        TaskConversation(model, permission, Modifier.weight(1f).fillMaxWidth())
    }
}
