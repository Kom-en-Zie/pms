package nl.komenzie.pms.app.designsystem.feedback

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

/** Tractie's loader: a turning arc. */
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp,
) {
    val colors = PmsTheme.colors
    val turn by rememberInfiniteTransition().animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.size(24.dp)) {
        val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
        val inset = strokeWidth.toPx() / 2
        val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
        drawArc(colors.border, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
        drawArc(colors.contentEmphasis, turn, 100f, false, Offset(inset, inset), arcSize, style = stroke)
    }
}
