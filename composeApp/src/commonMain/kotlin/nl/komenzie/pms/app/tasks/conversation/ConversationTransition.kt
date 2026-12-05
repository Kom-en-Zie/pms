package nl.komenzie.pms.app.tasks.conversation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import nl.komenzie.pms.app.designsystem.theme.Motion

/**
 * Opening a task's conversation slides it in from the right over the task, which moves a little
 * to the left; closing it slides it out to the right again. Both need an opaque background.
 */
internal fun conversationTransition(opening: Boolean): ContentTransform =
    if (opening) {
        slideInHorizontally(Motion.normal()) { it } togetherWith slideOutHorizontally(Motion.normal()) { -it / 4 }
    } else {
        // The conversation leaves on top of the task coming back.
        (slideInHorizontally(Motion.normal()) { -it / 4 } togetherWith slideOutHorizontally(Motion.normal()) { it })
            .apply { targetContentZIndex = -1f }
    }
