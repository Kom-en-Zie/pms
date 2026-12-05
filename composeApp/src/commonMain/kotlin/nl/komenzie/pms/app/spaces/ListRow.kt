package nl.komenzie.pms.app.spaces

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.HorizontalDivider
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatDate
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.list_status_CANCELLED
import nl.komenzie.pms.app.resources.list_status_COMPLETED
import nl.komenzie.pms.app.resources.list_status_ON_HOLD
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import org.jetbrains.compose.resources.stringResource

@Composable
private fun NavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = PmsTheme.colors.contentEmphasis)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PmsTheme.type.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitle?.invoke()
            }
            Icon(PmsIcons.ChevronRight, null, tint = PmsTheme.colors.contentSubtle)
        }
        HorizontalDivider()
    }
}

@Composable
internal fun ListRow(
    list: TaskListDto,
    /** Where the list lives, when that is not the space being shown. */
    location: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val period = listOfNotNull(list.startDate, list.endDate).map { formatDate(it) }.joinToString(" – ").takeIf { it.isNotEmpty() }
    val status =
        when (list.status) {
            TaskListStatus.ON_HOLD -> stringResource(Res.string.list_status_ON_HOLD)
            TaskListStatus.COMPLETED -> stringResource(Res.string.list_status_COMPLETED)
            TaskListStatus.CANCELLED -> stringResource(Res.string.list_status_CANCELLED)
            TaskListStatus.ACTIVE -> null
        }
    val subtitleText = listOfNotNull(location, period, status).joinToString(" · ")
    NavRow(
        if (list.kind == TaskListKind.PROJECT) PmsIcons.Event else PmsIcons.Section,
        list.name,
        subtitleText
            .takeIf {
                it.isNotEmpty()
            }?.let { { Text(it, style = PmsTheme.type.bodySmall, color = PmsTheme.colors.contentSubtle) } },
        modifier,
        onClick,
    )
}
