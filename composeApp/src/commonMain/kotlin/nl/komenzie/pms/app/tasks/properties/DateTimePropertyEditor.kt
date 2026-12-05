package nl.komenzie.pms.app.tasks.properties

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import nl.komenzie.pms.app.designsystem.date.DateChip
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.property_empty
import org.jetbrains.compose.resources.stringResource

/** A date with a time: a date chip plus the time as text (09:30). */
@Composable
internal fun DateTimePropertyEditor(
    dateTime: LocalDateTime?,
    canEdit: Boolean,
    onChange: (LocalDateTime?) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DateChip(dateTime?.date, stringResource(Res.string.property_empty), { date ->
            onChange(date?.let { LocalDateTime(it, dateTime?.time ?: LocalTime(0, 0)) })
        }, enabled = canEdit)
        if (dateTime != null) {
            InlineTextValue(dateTime.time.toString().take(5), canEdit, Modifier.width(96.dp)) { text ->
                runCatching { LocalTime.parse(if (text.length == 4) "0$text" else text) }.getOrNull()?.let { time ->
                    onChange(LocalDateTime(dateTime.date, time))
                }
            }
        }
    }
}
