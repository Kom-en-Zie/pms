package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/** A thin bar that shows something is busy (an upload). */
@Composable
fun LinearProgressIndicator(modifier: Modifier = Modifier) {
    val colors = PmsTheme.colors
    val position by rememberInfiniteTransition().animateFloat(
        -0.4f,
        1f,
        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.fillMaxWidth().height(2.dp)) {
        drawRect(colors.border)
        val start = (position * size.width).coerceAtLeast(0f)
        val end = ((position + 0.4f) * size.width).coerceAtMost(size.width)
        if (end > start) drawRect(colors.contentEmphasis, Offset(start, 0f), Size(end - start, size.height))
    }
}
