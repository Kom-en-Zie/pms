package nl.komenzie.pms.app.lists.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/** Where a dragged card will land: an empty slot as tall as the card. */
@Composable
internal fun DropPlaceholder(
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = PmsTheme.shapes.large
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(PmsTheme.colors.emphasisSecondary)
            .border(1.dp, PmsTheme.colors.border, shape),
    )
}
