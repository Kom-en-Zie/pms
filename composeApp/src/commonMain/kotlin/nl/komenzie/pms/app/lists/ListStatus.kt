package nl.komenzie.pms.app.lists

import androidx.compose.runtime.Composable
import nl.komenzie.pms.app.format.formatDate
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.list_status_ACTIVE
import nl.komenzie.pms.app.resources.list_status_CANCELLED
import nl.komenzie.pms.app.resources.list_status_COMPLETED
import nl.komenzie.pms.app.resources.list_status_ON_HOLD
import nl.komenzie.pms.shared.list.TaskListDto
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import org.jetbrains.compose.resources.stringResource

@Composable
fun statusLabel(status: TaskListStatus): String =
    stringResource(
        when (status) {
            TaskListStatus.ACTIVE -> Res.string.list_status_ACTIVE
            TaskListStatus.ON_HOLD -> Res.string.list_status_ON_HOLD
            TaskListStatus.COMPLETED -> Res.string.list_status_COMPLETED
            TaskListStatus.CANCELLED -> Res.string.list_status_CANCELLED
        },
    )

/** The project's dates and, when not active, its status. */
@Composable
internal fun listSubtitle(list: TaskListDto): String? =
    listOfNotNull(
        listOfNotNull(list.startDate, list.endDate).map { formatDate(it) }.joinToString(" – ").takeIf { it.isNotEmpty() },
        list.status.takeIf { list.kind == TaskListKind.PROJECT && it != TaskListStatus.ACTIVE }?.let { statusLabel(it) },
    ).joinToString(" · ").takeIf { it.isNotEmpty() }
