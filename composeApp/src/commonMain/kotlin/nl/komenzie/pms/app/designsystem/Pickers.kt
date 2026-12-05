package nl.komenzie.pms.app.designsystem

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_save
import nl.komenzie.pms.app.resources.task_clear_date
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/** A chip that shows a date (or [placeholder]) and opens a date picker. */
@OptIn(ExperimentalMaterial3Api::class)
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
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.atStartOfDayIn(TimeZone.UTC)?.toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    open = false
                    onChange(state.selectedDateMillis?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date })
                }) { Text(stringResource(Res.string.action_save)) }
            },
            dismissButton = {
                Row {
                    if (date != null) {
                        TextButton(onClick = {
                            open = false
                            onChange(null)
                        }) { Text(stringResource(Res.string.task_clear_date)) }
                        Spacer(Modifier.width(8.dp))
                    }
                    TextButton(onClick = { open = false }) { Text(stringResource(Res.string.action_cancel)) }
                }
            },
        ) { DatePicker(state) }
    }
}
