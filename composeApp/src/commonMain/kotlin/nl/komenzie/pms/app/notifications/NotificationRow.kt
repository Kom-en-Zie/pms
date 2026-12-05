package nl.komenzie.pms.app.notifications

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.feedback.AccentDot
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.notif_comment_added
import nl.komenzie.pms.app.resources.notif_comment_mentioned
import nl.komenzie.pms.app.resources.notif_other
import nl.komenzie.pms.app.resources.notif_task_assigned
import nl.komenzie.pms.app.resources.notif_task_stage_changed
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.notification.NotificationTypes
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NotificationRow(
    notification: NotificationDto,
    selected: Boolean,
    model: NotificationsModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unread = notification.readAt == null
    val colors = PmsTheme.colors
    // Unread: a quiet grey row with the accent dot. The one whose task is open gets a bar, like a selected row.
    val background by animateColorAsState(
        when {
            selected -> colors.selected
            unread -> colors.emphasisSecondary
            else -> Color.Transparent
        },
        Motion.normal(),
    )
    val bar = if (colors.isDark) Brand.gradient else SolidColor(colors.contentEmphasis)
    val actor = model.graph.users.name(notification.actorId)

    fun data(key: String) = (notification.data[key] as? JsonPrimitive)?.contentOrNull ?: ""
    val text =
        when (notification.type) {
            NotificationTypes.TASK_ASSIGNED -> {
                stringResource(Res.string.notif_task_assigned, actor, data("title"))
            }

            NotificationTypes.TASK_STAGE_CHANGED -> {
                stringResource(
                    Res.string.notif_task_stage_changed,
                    actor,
                    data("title"),
                    data("stageName"),
                )
            }

            NotificationTypes.COMMENT_ADDED -> {
                stringResource(Res.string.notif_comment_added, actor, data("title"))
            }

            NotificationTypes.COMMENT_MENTIONED -> {
                stringResource(Res.string.notif_comment_mentioned, actor, data("title"))
            }

            else -> {
                stringResource(Res.string.notif_other, actor, notification.type)
            }
        }
    Column(
        modifier
            .background(background)
            .drawBehind { if (selected) drawRect(bar, size = Size(4.dp.toPx(), size.height)) },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(actor, 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(text, style = PmsTheme.type.bodySmall)
                Text(
                    formatRelative(notification.createdAt),
                    style = PmsTheme.type.caption,
                    color = PmsTheme.colors.contentSubtle,
                )
            }
            if (unread) AccentDot()
        }
        HorizontalDivider(color = PmsTheme.colors.borderSubtle)
    }
}
