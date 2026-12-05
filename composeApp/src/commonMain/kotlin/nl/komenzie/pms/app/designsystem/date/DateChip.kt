package nl.komenzie.pms.app.designsystem.date

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import nl.komenzie.pms.app.designsystem.chip.AssistChip
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.format.formatDate

/** A chip that shows a date (or [placeholder]) and opens a calendar. */
@Composable
fun DateChip(
    date: LocalDate?,
    placeholder: String,
    onChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: (@Composable (LocalDate) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    AssistChip(
        onClick = { open = true },
        enabled = enabled,
        leadingIcon = { Icon(PmsIcons.Event, null, Modifier.size(18.dp)) },
        label = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (date == null) Text(placeholder) else label?.invoke(date) ?: Text(formatDate(date))
            }
        },
        modifier = modifier,
    )
    if (open) {
        CalendarDialog(
            initial = date,
            onDismiss = { open = false },
            onPick = {
                open = false
                onChange(it)
            },
        )
    }
}
