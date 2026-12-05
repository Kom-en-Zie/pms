package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.history_changes
import nl.komenzie.pms.app.tasks.TaskModel
import nl.komenzie.pms.shared.activity.ActivityDto
import org.jetbrains.compose.resources.stringResource

/** Width of the column with avatars and history icons, so comments and changes line up. */
internal val GutterWidth = 32.dp

/**
 * The changes to a task between two comments, quiet so the comments stand out. A single change is
 * shown as is; more fold into "3 wijzigingen", which opens on a tap.
 */
@Composable
internal fun HistoryGroup(
    changes: List<ActivityDto>,
    model: TaskModel,
) {
    if (changes.size == 1) {
        HistoryLine(changes.single(), model, icon = true)
        return
    }
    var open by rememberSaveable(changes.first().id.toString()) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 0f else -90f, Motion.fast())
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(PmsTheme.shapes.small)
                .clickable(role = Role.Button) { open = !open }
                .heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HistoryIcon()
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(Res.string.history_changes, changes.size),
                style = PmsTheme.type.bodySmall,
                color = PmsTheme.colors.contentSubtle,
            )
            Icon(PmsIcons.ExpandMore, null, Modifier.size(16.dp).rotate(rotation), tint = PmsTheme.colors.contentSubtle)
            Spacer(Modifier.weight(1f))
            Text(formatRelative(changes.last().occurredAt), style = PmsTheme.type.caption, color = PmsTheme.colors.contentSubtle)
        }
        AnimatedVisibility(
            open,
            enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
            exit = shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
        ) {
            Column(Modifier.padding(top = Space.XS), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
                changes.forEach { HistoryLine(it, model, icon = false) }
            }
        }
    }
}

@Composable
private fun HistoryLine(
    change: ActivityDto,
    model: TaskModel,
    icon: Boolean,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon) {
            HistoryIcon()
        } else {
            Box(Modifier.width(GutterWidth), contentAlignment = Alignment.Center) {
                Box(Modifier.size(4.dp).background(PmsTheme.colors.borderEmphasis, CircleShape))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            activityText(change, model),
            style = PmsTheme.type.bodySmall,
            color = PmsTheme.colors.contentSubtle,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Space.S))
        Text(formatRelative(change.occurredAt), style = PmsTheme.type.caption, color = PmsTheme.colors.contentSubtle)
    }
}

@Composable
private fun HistoryIcon() {
    Box(Modifier.width(GutterWidth), contentAlignment = Alignment.Center) {
        Icon(PmsIcons.History, null, Modifier.size(16.dp), tint = PmsTheme.colors.contentSubtle)
    }
}
