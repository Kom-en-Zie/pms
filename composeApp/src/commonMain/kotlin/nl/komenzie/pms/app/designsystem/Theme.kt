package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.shared.workflow.StageCategory

private val Light =
    lightColorScheme(
        primary = Color(0xFF2F5BBE),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBE4FF),
        onPrimaryContainer = Color(0xFF00184A),
        secondary = Color(0xFF575E71),
        secondaryContainer = Color(0xFFDCE2F9),
        tertiary = Color(0xFF00696E),
        tertiaryContainer = Color(0xFF9EF0F5),
        background = Color(0xFFFAF9FD),
        surface = Color(0xFFFAF9FD),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF4F3F8),
        surfaceContainer = Color(0xFFEEEDF2),
        surfaceContainerHigh = Color(0xFFE8E7EC),
    )

private val Dark =
    darkColorScheme(
        primary = Color(0xFFB3C5FF),
        onPrimary = Color(0xFF002A77),
        primaryContainer = Color(0xFF0F43A4),
        onPrimaryContainer = Color(0xFFDBE4FF),
        secondary = Color(0xFFC0C6DC),
        secondaryContainer = Color(0xFF404659),
        tertiary = Color(0xFF82D3D8),
        tertiaryContainer = Color(0xFF004F53),
        background = Color(0xFF111318),
        surface = Color(0xFF111318),
        surfaceContainerLowest = Color(0xFF0C0E13),
        surfaceContainerLow = Color(0xFF191B20),
        surfaceContainer = Color(0xFF1D2024),
        surfaceContainerHigh = Color(0xFF282A2F),
    )

/** PMS theme: follows the system light/dark setting (dark matters in a dimmed auditorium). */
@Composable
fun PmsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)),
        content = content,
    )
}

/**
 * Motion: short and snappy, so nothing waits for an animation. Everything stays interactive while
 * animating; durations are kept well under the time it takes to aim for the next tap.
 */
object Motion {
    const val FAST = 120
    const val NORMAL = 180
    const val SLOW = 220

    fun <T> fast(): FiniteAnimationSpec<T> = tween(FAST, easing = FastOutSlowInEasing)

    fun <T> normal(): FiniteAnimationSpec<T> = tween(NORMAL, easing = FastOutSlowInEasing)

    /** For items moving to a new place in a list. */
    val placement = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
}

/** Colour of a stage chip: the stage's own colour, else one per category. */
fun stageColor(
    color: String?,
    category: StageCategory,
): Color =
    parseHexColor(color) ?: when (category) {
        StageCategory.NOT_STARTED -> Color(0xFF757575)
        StageCategory.IN_PROGRESS -> Color(0xFF1E88E5)
        StageCategory.DONE -> Color(0xFF43A047)
        StageCategory.CANCELLED -> Color(0xFF8D6E63)
    }

fun parseHexColor(hex: String?): Color? =
    hex
        ?.takeIf { it.length == 7 && it.startsWith("#") }
        ?.substring(1)
        ?.toLongOrNull(16)
        ?.let { Color(0xFF000000 or it) }
