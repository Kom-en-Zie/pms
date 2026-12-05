package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/** Tractie's page header for a top-level screen: a large bold title with the actions beside it. */
@Composable
fun PmsCenteredTopBar(
    title: String,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = pageMargin(), end = Space.XS, top = Space.L, bottom = Space.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = PmsTheme.type.title,
            color = PmsTheme.colors.contentEmphasis,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}
