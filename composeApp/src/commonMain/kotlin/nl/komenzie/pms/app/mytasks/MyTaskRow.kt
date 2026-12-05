package nl.komenzie.pms.app.mytasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.StageMenu
import nl.komenzie.pms.app.components.TaskMeta
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.Checkbox
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.shared.task.MyTaskDto

@Composable
internal fun MyTaskRow(
    item: MyTaskDto,
    model: MyTasksModel,
    modifier: Modifier = Modifier,
) {
    val done = item.task.completedAt != null
    val fade by animateFloatAsState(if (done) 0.55f else 1f, Motion.fast())
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    model.graph.navigator.push(Route.Task(item.task.id))
                }.heightIn(min = 64.dp)
                .padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(done, onCheckedChange = { model.toggleDone(item) })
            Column(Modifier.weight(1f).alpha(fade).padding(vertical = 8.dp)) {
                Text(
                    item.task.title,
                    style = PmsTheme.type.body,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.spaceName} › ${item.listName}",
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                    maxLines = 1,
                )
                TaskMeta(item.task.copy(assigneeIds = emptyList()), emptyList())
            }
            StageMenu(item.stage, item.stages, enabled = true) { model.setStage(item, it) }
        }
        HorizontalDivider(Modifier.padding(start = 52.dp), color = PmsTheme.colors.borderSubtle)
    }
}
