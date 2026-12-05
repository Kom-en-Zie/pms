package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.Card

/** Text styles from Tractie's type scale (Roboto, line height 1.5), larger on wide screens. */
@Immutable
class PmsType(
    /** Page titles (Tractie size-xxxl, bold). */
    val title: TextStyle,
    /** Section headings and dialog titles (size-xl, bold). */
    val heading: TextStyle,
    /** Card and group titles (size-l, bold). */
    val subheading: TextStyle,
    /** Running text and list titles (size-m). */
    val body: TextStyle,
    /** Secondary text, metadata (size-s). */
    val bodySmall: TextStyle,
    /** Labels above fields, tabs and small headers (size-s, bold). */
    val label: TextStyle,
    /** Tags, badges and timestamps (size-xs). */
    val caption: TextStyle,
    /** Button text (size-m, bold). */
    val button: TextStyle,
)

internal fun typeScale(wide: Boolean): PmsType {
    fun style(
        size: Int,
        weight: FontWeight = FontWeight.Normal,
        lineHeight: Double = 1.5,
    ) = TextStyle(fontSize = size.sp, fontWeight = weight, lineHeight = lineHeight.em)
    return PmsType(
        title = style(if (wide) 28 else 22, FontWeight.Bold, 1.25),
        heading = style(if (wide) 20 else 18, FontWeight.Bold, 1.3),
        subheading = style(if (wide) 18 else 16, FontWeight.Bold, 1.4),
        body = style(16),
        bodySmall = style(14),
        label = style(14, FontWeight.Bold),
        caption = style(12),
        button = style(16, FontWeight.Bold),
    )
}
