package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.runtime.Composable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.activity_assignee_added
import nl.komenzie.pms.app.resources.activity_assignee_removed
import nl.komenzie.pms.app.resources.activity_moved
import nl.komenzie.pms.app.resources.activity_other
import nl.komenzie.pms.app.resources.activity_property_changed
import nl.komenzie.pms.app.resources.activity_stage_changed
import nl.komenzie.pms.app.resources.activity_task_created
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.activity.ActivityDto
import nl.komenzie.pms.shared.activity.ActivityTypes
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/** A change to a task in words: "Anna zette de fase op Klaar". */
@Composable
internal fun activityText(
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
