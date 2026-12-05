package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/** Tractie's section header: a bold heading for a group of content, with optional actions. */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = Space.XL, bottom = Space.S), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = PmsTheme.type.subheading, color = PmsTheme.colors.contentEmphasis, modifier = Modifier.weight(1f))
        trailing()
    }
}
