package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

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
