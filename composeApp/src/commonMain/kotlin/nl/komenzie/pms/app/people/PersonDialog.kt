package nl.komenzie.pms.app.people

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.feedback.LoadContent
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.designsystem.overlay.Modal
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.navigation.Route
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_close
import nl.komenzie.pms.app.resources.person_no_visible_open_tasks
import nl.komenzie.pms.app.resources.person_open_tasks_title
import nl.komenzie.pms.shared.live.EntityType
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/**
 * Someone's profile, opened from an @-mention: their teams and those of their open tasks you can
 * see. Opening a task closes it.
 */
@Composable
fun PersonDialog(
    id: Uuid,
    onDismiss: () -> Unit,
) {
    val graph = LocalGraph.current
    val scope = rememberCoroutineScope()
    val profile = remember(id) { profileResource(graph, scope, id) }
    LaunchedEffect(profile) {
        graph.changes(EntityType.TASK, EntityType.USER, EntityType.DIRECTORY_GROUP, EntityType.SPACE_GRANT).collect { profile.refresh() }
    }
    val state by profile.state.collectAsState()
    val users by graph.users.users.collectAsState()
    val loaded = state.valueOrNull
    val user = loaded?.user ?: users[id]

    Modal(onDismiss, closeLabel = stringResource(Res.string.action_close)) {
        PersonHeader(
            name = user?.displayName ?: graph.users.name(id),
            isMe = id == graph.me.user.id,
            isActive = user?.isActive ?: true,
            teams = loaded?.teams.orEmpty(),
            large = true,
            // Clear of the cross.
            modifier = Modifier.padding(end = 40.dp),
        )
        SectionHeader(stringResource(Res.string.person_open_tasks_title))
        LoadContent(state, profile::refresh, Modifier.fillMaxWidth()) { value ->
            if (value.openTasks.isEmpty()) {
                Text(
                    stringResource(Res.string.person_no_visible_open_tasks),
                    style = PmsTheme.type.bodySmall,
                    color = PmsTheme.colors.contentSubtle,
                )
            } else {
                Column {
                    value.openTasks.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = PmsTheme.colors.borderSubtle)
                        // Replaces the profile, so back returns to where it was opened.
                        ProfileTaskRow(item, onOpen = { graph.navigator.replace(Route.Task(item.task.id)) })
                    }
                }
            }
        }
    }
}
