package nl.komenzie.pms.app.tasks.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.activity_assignee_added
import nl.komenzie.pms.app.resources.activity_assignee_removed
import nl.komenzie.pms.app.resources.activity_moved
import nl.komenzie.pms.app.resources.activity_other
import nl.komenzie.pms.app.resources.activity_property_changed
import nl.komenzie.pms.app.resources.activity_stage_changed
import nl.komenzie.pms.app.resources.activity_task_created
import nl.komenzie.pms.app.resources.task_activity
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.activity.ActivityTypes
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

@Composable
internal fun ActivitySection(model: TaskModel) {
    var open by remember { mutableStateOf(false) }
    val activity by model.activity.state.collectAsState()
    val rotation by animateFloatAsState(if (open) 0f else -90f, Motion.fast())
    SectionHeader(
        stringResource(Res.string.task_activity),
        Modifier.clickable {
            open = !open
        },
    ) { Icon(PmsIcons.ExpandMore, null, Modifier.rotate(rotation)) }
    AnimatedVisibility(
        open,
        enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
        exit =
            shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.widthIn(max = ReadableWidth)) {
            activity.valueOrNull.orEmpty().forEach { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(activityText(entry, model), style = PmsTheme.type.bodySmall, modifier = Modifier.weight(1f))
                    Text(
                        formatRelative(entry.occurredAt),
                        style = PmsTheme.type.caption,
                        color = PmsTheme.colors.contentSubtle,
                    )
                }
            }
        }
    }
}

@Composable
private fun activityText(
    entry: ActivityDto,
    model: TaskModel,
): String {
    val actor = model.graph.users.name(entry.actorId)

    fun data(key: String) = (entry.data[key] as? JsonPrimitive)?.contentOrNull
    return when (entry.type) {
        ActivityTypes.TASK_CREATED -> {
            stringResource(Res.string.activity_task_created, actor)
        }

        ActivityTypes.TASK_STAGE_CHANGED -> {
            stringResource(
                Res.string.activity_stage_changed,
                actor,
                model.stages.firstOrNull { it.id.toString() == data("to") }?.name ?: "?",
            )
        }

        ActivityTypes.TASK_MOVED -> {
            stringResource(Res.string.activity_moved, actor)
        }

        ActivityTypes.TASK_ASSIGNEE_ADDED -> {
            stringResource(Res.string.activity_assignee_added, actor, model.graph.users.name(data("userId")?.let { Uuid.parseOrNull(it) }))
        }

        ActivityTypes.TASK_ASSIGNEE_REMOVED -> {
            stringResource(
                Res.string.activity_assignee_removed,
                actor,
                model.graph.users.name(data("userId")?.let { Uuid.parseOrNull(it) }),
            )
        }

        ActivityTypes.TASK_PROPERTY_CHANGED -> {
            stringResource(Res.string.activity_property_changed, actor)
        }

        else -> {
            stringResource(Res.string.activity_other, actor, entry.type)
        }
    }
}
