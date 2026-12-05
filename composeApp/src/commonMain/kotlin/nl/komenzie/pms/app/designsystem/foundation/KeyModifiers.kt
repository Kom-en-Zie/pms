package nl.komenzie.pms.app.designsystem.foundation

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** Runs [action] when Enter is pressed (Shift+Enter is left alone) in a text field. */
fun Modifier.onEnter(action: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter) && !event.isShiftPressed) {
            action()
            true
        } else {
            false
        }
    }

/** Runs [action] when Escape is pressed, e.g. to cancel inline editing. */
fun Modifier.onEscape(action: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
            action()
            true
        } else {
            false
        }
    }
