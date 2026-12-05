package nl.komenzie.pms.shared.task

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import nl.komenzie.pms.shared.validation.ValidationError

object TaskValidation {
    const val TITLE_MAX_LENGTH = 500

    fun times(
        startDate: LocalDate?,
        startTime: LocalTime?,
        dueDate: LocalDate?,
        dueTime: LocalTime?,
    ): List<ValidationError> =
        buildList {
            if (startTime != null && startDate == null) add(ValidationError("startTime", "requires_date"))
            if (dueTime != null && dueDate == null) add(ValidationError("dueTime", "requires_date"))
            if (startDate != null && dueDate != null && dueDate < startDate) add(ValidationError("dueDate", "before_start"))
        }
}
