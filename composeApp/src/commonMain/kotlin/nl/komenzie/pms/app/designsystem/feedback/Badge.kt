package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/** A count on an icon (unread notifications): the accent gradient with black numbers. */
@Composable
fun Badge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .heightIn(min = 16.dp)
            .widthIn(min = 16.dp)
            .clip(PmsTheme.shapes.pill)
            .background(Brand.gradient)
            .padding(horizontal = Space.XS),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count >
                99
            ) {
                "99+"
            } else {
                count.toString()
            },
            style = PmsTheme.type.caption,
            color = Brand.OnGradient,
            fontWeight = FontWeight.Bold,
        )
    }
}
