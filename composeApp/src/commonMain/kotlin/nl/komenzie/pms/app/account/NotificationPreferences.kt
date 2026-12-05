package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.Switch
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.notif_pref_comment_added
import nl.komenzie.pms.app.resources.notif_pref_comment_mentioned
import nl.komenzie.pms.app.resources.notif_pref_task_assigned
import nl.komenzie.pms.app.resources.notif_pref_task_stage_changed
import nl.komenzie.pms.shared.notification.NotificationTypes
import org.jetbrains.compose.resources.stringResource

/** A switch per kind of notification; off means muted. */
@Composable
internal fun NotificationPreferences(
    muted: Set<String>,
    enabled: Boolean,
    onChange: (type: String, mute: Boolean) -> Unit,
) {
    Column(Modifier.widthIn(max = ReadableWidth)) {
        listOf(
            NotificationTypes.TASK_ASSIGNED to Res.string.notif_pref_task_assigned,
            NotificationTypes.TASK_STAGE_CHANGED to Res.string.notif_pref_task_stage_changed,
            NotificationTypes.COMMENT_ADDED to Res.string.notif_pref_comment_added,
            NotificationTypes.COMMENT_MENTIONED to Res.string.notif_pref_comment_mentioned,
        ).forEach { (type, label) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(label), modifier = Modifier.weight(1f))
                Switch(checked = type !in muted, onCheckedChange = { onChange(type, !it) }, enabled = enabled)
            }
        }
    }
}
