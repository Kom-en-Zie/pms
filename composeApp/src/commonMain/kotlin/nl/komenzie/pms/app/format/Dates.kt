package nl.komenzie.pms.app.format

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.date_today
import nl.komenzie.pms.app.resources.date_tomorrow
import nl.komenzie.pms.app.resources.months_short
import nl.komenzie.pms.app.resources.time_hours
import nl.komenzie.pms.app.resources.time_minutes
import nl.komenzie.pms.app.resources.time_now
import nl.komenzie.pms.app.resources.time_yesterday
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** "vandaag", "morgen", "5 dec" or "5 dec 2027". */
@Composable
fun formatDate(date: LocalDate): String {
    val months = stringArrayResource(Res.array.months_short)
    val now = today()
    return when (now.daysUntil(date)) {
        0 -> stringResource(Res.string.date_today)
        1 -> stringResource(Res.string.date_tomorrow)
        else -> "${date.day} ${months.getOrElse(date.month.ordinal) { "" }}" + if (date.year != now.year) " ${date.year}" else ""
    }
}

/** "zojuist", "5 min geleden", "gisteren", "5 dec". */
@Composable
fun formatRelative(instant: Instant): String {
    val seconds = (Clock.System.now() - instant).inWholeSeconds
    return when {
        seconds < 60 -> stringResource(Res.string.time_now)
        seconds < 3600 -> stringResource(Res.string.time_minutes, (seconds / 60).toInt())
        seconds < 24 * 3600 -> stringResource(Res.string.time_hours, (seconds / 3600).toInt())
        seconds < 48 * 3600 -> stringResource(Res.string.time_yesterday)
        else -> formatDate(instant.toLocalDateTime(TimeZone.currentSystemDefault()).date)
    }
}
