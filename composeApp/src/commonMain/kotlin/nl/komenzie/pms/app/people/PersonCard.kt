package nl.komenzie.pms.app.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.person_no_open_tasks
import nl.komenzie.pms.app.resources.person_open
import nl.komenzie.pms.app.resources.person_open_tasks
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

/**
 * What hovering someone's name shows: who it is, their teams and how many open tasks they have.
 * The name and avatar show at once; the rest fills in. A click opens their profile.
 */
@Composable
internal fun PersonCard(
    id: Uuid,
    onOpen: () -> Unit,
) {
    val graph = LocalGraph.current
    val scope = rememberCoroutineScope()
    val profile = remember(id) { profileResource(graph, scope, id) }
    val state by profile.state.collectAsState()
    val users by graph.users.users.collectAsState()
    val loaded = state.valueOrNull
    val user = loaded?.user ?: users[id]
    Column(
        Modifier
            .width(288.dp)
            .clip(PmsTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.person_open), onClick = onOpen)
            .padding(Space.M),
        verticalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        PersonHeader(
            name = user?.displayName ?: graph.users.name(id),
            isMe = id == graph.me.user.id,
            isActive = user?.isActive ?: true,
            teams = loaded?.teams.orEmpty(),
            large = false,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.S)) {
            Icon(PmsIcons.Tasks, null, Modifier.size(16.dp), tint = PmsTheme.colors.contentSubtle)
            val count = loaded?.openTasks?.size
            Text(
                when (count) {
                    null -> "…"
                    0 -> stringResource(Res.string.person_no_open_tasks)
                    else -> pluralStringResource(Res.plurals.person_open_tasks, count, count)
                },
                style = PmsTheme.type.bodySmall,
                color = PmsTheme.colors.contentSubtle,
            )
        }
    }
}
