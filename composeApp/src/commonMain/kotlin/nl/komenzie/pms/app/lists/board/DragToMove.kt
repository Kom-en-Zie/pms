package nl.komenzie.pms.app.lists.board

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Picks something up to drag it: with a mouse as soon as it moves with the button down, otherwise
 * (touch, pen) after a long press, so a swipe still scrolls. [onPickUp] gets the pointer; following it
 * from there is up to the caller, as what is picked up usually leaves its place (and this modifier).
 */
internal fun Modifier.dragToMove(
    key: Any,
    enabled: Boolean,
    onPickUp: (PointerInputChange) -> Unit,
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(key) {
            awaitEachGesture {
                // Not only unconsumed: a clickable inside takes the down for itself.
                val down = awaitFirstDown(requireUnconsumed = false)
                val mouse = down.type == PointerType.Mouse
                if (mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                val start =
                    if (mouse) {
                        awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    } else {
                        awaitLongPressOrCancellation(down.id)
                    }
                if (start != null) {
                    start.consume()
                    onPickUp(start)
                }
            }
        }
    }
