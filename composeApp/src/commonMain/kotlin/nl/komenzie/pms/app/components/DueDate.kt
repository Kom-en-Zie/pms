package nl.komenzie.pms.app.components

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.format.formatDate
import nl.komenzie.pms.app.format.today

/** A due date; red when overdue. */
@Composable
fun DueDate(
    date: LocalDate,
    done: Boolean,
) {
    val overdue = !done && date < today()
    Text(
        formatDate(date),
        style = PmsTheme.type.bodySmall,
        color = if (overdue) PmsTheme.colors.error else PmsTheme.colors.contentSubtle,
    )
}
