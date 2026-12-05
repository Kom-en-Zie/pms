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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.shared.workflow.StageCategory

/**
 * The colours of the Kom en Zie logo: figures in a gradient from gold (top) to white (bottom) on a
 * black disc. Measured from the logo on komenzie.nl.
 *
 * Gold is only ever used as this gradient, as the accent (see Accent.kt), never as a flat colour.
 * Everything else is black, white and greys, so the gradient is the one thing that stands out.
 */
object Brand {
    val Black = Color(0xFF000000)

    /** Top of the gradient: the deepest gold in the logo. */
    val Gold = Color(0xFFE3C982)

    /** Bottom of the gradient. */
    val White = Color(0xFFFEFDFB)

    /** The logo's gradient, gold at the top to white at the bottom. */
    val gradient = Brush.verticalGradient(listOf(Gold, White))

    /** Content on the gradient: black, as on the logo's disc. */
    val OnGradient = Color(0xFF111111)
}

// Neutral roles only: black ink on white, or light ink on (near) black like the logo's disc.
// The gold-to-white gradient is drawn on top of this where something is the accent.
private val Light =
    lightColorScheme(
        primary = Color(0xFF111111),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE6E6E6),
        onPrimaryContainer = Color(0xFF111111),
        inversePrimary = Brand.White,
        secondary = Color(0xFF5C5C5C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8E8E8),
        onSecondaryContainer = Color(0xFF111111),
        tertiary = Color(0xFF111111),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE8E8E8),
        onTertiaryContainer = Color(0xFF111111),
        background = Color(0xFFFCFCFC),
        onBackground = Color(0xFF1A1A1A),
        surface = Color(0xFFFCFCFC),
        onSurface = Color(0xFF1A1A1A),
        surfaceVariant = Color(0xFFE4E4E4),
        onSurfaceVariant = Color(0xFF4A4A4A),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF2E2E2E),
        inverseOnSurface = Color(0xFFF2F2F2),
        outline = Color(0xFF7A7A7A),
        outlineVariant = Color(0xFFCFCFCF),
        surfaceBright = Color(0xFFFCFCFC),
        surfaceDim = Color(0xFFDADADA),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF6F6F6),
        surfaceContainer = Color(0xFFF0F0F0),
        surfaceContainerHigh = Color(0xFFEAEAEA),
        surfaceContainerHighest = Color(0xFFE4E4E4),
    )

private val Dark =
    darkColorScheme(
        primary = Color(0xFFF2F2F2),
        onPrimary = Color(0xFF111111),
        primaryContainer = Color(0xFF2E2E2E),
        onPrimaryContainer = Color(0xFFF2F2F2),
        inversePrimary = Color(0xFF111111),
        secondary = Color(0xFFC4C4C4),
        onSecondary = Color(0xFF1E1E1E),
        secondaryContainer = Color(0xFF2C2C2C),
        onSecondaryContainer = Color(0xFFF2F2F2),
        tertiary = Color(0xFFF2F2F2),
        onTertiary = Color(0xFF111111),
        tertiaryContainer = Color(0xFF333333),
        onTertiaryContainer = Color(0xFFF2F2F2),
        background = Color(0xFF0D0D0D),
        onBackground = Color(0xFFECECEC),
        surface = Color(0xFF0D0D0D),
        onSurface = Color(0xFFECECEC),
        surfaceVariant = Color(0xFF444444),
        onSurfaceVariant = Color(0xFFC6C6C6),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFFECECEC),
        inverseOnSurface = Color(0xFF2E2E2E),
        outline = Color(0xFF8F8F8F),
        outlineVariant = Color(0xFF3F3F3F),
        surfaceBright = Color(0xFF343434),
        surfaceDim = Color(0xFF0D0D0D),
        surfaceContainerLowest = Brand.Black,
        surfaceContainerLow = Color(0xFF151515),
        surfaceContainer = Color(0xFF1A1A1A),
        surfaceContainerHigh = Color(0xFF242424),
        surfaceContainerHighest = Color(0xFF2F2F2F),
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
