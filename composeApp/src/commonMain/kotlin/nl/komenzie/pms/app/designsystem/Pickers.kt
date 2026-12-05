package nl.komenzie.pms.app.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_cancel
import nl.komenzie.pms.app.resources.action_save
import nl.komenzie.pms.app.resources.calendar_next_month
import nl.komenzie.pms.app.resources.calendar_previous_month
import nl.komenzie.pms.app.resources.days
import nl.komenzie.pms.app.resources.months
import nl.komenzie.pms.app.resources.task_clear_date
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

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

/** Tractie's calendar in a dialog: a month of days, Monday first; picks one date (or clears it). */
@Composable
fun CalendarDialog(
    initial: LocalDate?,
    onDismiss: () -> Unit,
    onPick: (LocalDate?) -> Unit,
) {
    val today = today()
    var selected by remember { mutableStateOf(initial) }
    var month by remember { mutableStateOf((initial ?: today).let { LocalDate(it.year, it.month.number, 1) }) }
    val monthNames = stringArrayResource(Res.array.months)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${monthNames.getOrElse(month.month.ordinal) { "" }} ${month.year}", Modifier.weight(1f))
                IconButton(onClick = { month = month.minus(1, DateTimeUnit.MONTH) }) {
                    Icon(PmsIcons.ChevronLeft, stringResource(Res.string.calendar_previous_month))
                }
                IconButton(onClick = { month = month.plus(1, DateTimeUnit.MONTH) }) {
                    Icon(PmsIcons.ChevronRight, stringResource(Res.string.calendar_next_month))
                }
            }
        },
        text = { MonthGrid(month, selected, today) { selected = it } },
        confirmButton = { Button(onClick = { onPick(selected) }) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.S)) {
                if (initial != null) TextButton(onClick = { onPick(null) }) { Text(stringResource(Res.string.task_clear_date)) }
                OutlinedButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
            }
        },
    )
}

@Composable
private fun MonthGrid(
    first: LocalDate,
    selected: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = PmsTheme.colors
    val dayNames = stringArrayResource(Res.array.days)
    val length = first.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    val lead = first.dayOfWeek.isoDayNumber - 1
    val cells = List(lead) { null } + (1..length).map { LocalDate(first.year, first.month.number, it) }
    Column {
        Row {
            dayNames.forEach { name ->
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Text(name.take(2), style = PmsTheme.type.caption, color = colors.contentSubtle)
                }
            }
        }
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) Box(Modifier.size(40.dp)) else Day(date, date == selected, date == today) { onSelect(date) }
                }
            }
        }
    }
}

@Composable
private fun Day(
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
) {
    val colors = PmsTheme.colors
    val onBlack = accentOnBlack()
    val shape = PmsTheme.shapes.small
    Box(
        Modifier
            .size(40.dp)
            .clip(shape)
            .then(if (selected) Modifier.background(if (onBlack) SolidColor(Brand.Black) else Brand.gradient) else Modifier)
            .then(if (today && !selected) Modifier.border(1.dp, colors.contentEmphasis, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.day.toString(),
            style = PmsTheme.type.bodySmall,
            fontWeight = if (selected || today) FontWeight.Bold else null,
            color =
                when {
                    !selected -> colors.content
                    onBlack -> Brand.White
                    else -> Brand.OnGradient
                },
            modifier = if (selected && onBlack) Modifier.gradientContent() else Modifier,
        )
    }
}
