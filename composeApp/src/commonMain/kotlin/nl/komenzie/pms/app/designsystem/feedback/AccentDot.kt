package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.accentOnBlack
import nl.komenzie.pms.app.designsystem.theme.Brand

/** A small dot marking something new: the gradient on black. */
@Composable
fun AccentDot(modifier: Modifier = Modifier) {
    if (accentOnBlack()) {
        Box(modifier.size(12.dp).background(Brand.Black, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(6.dp).background(Brand.gradient, CircleShape))
        }
    } else {
        Box(modifier.size(10.dp).background(Brand.gradient, CircleShape))
    }
}
