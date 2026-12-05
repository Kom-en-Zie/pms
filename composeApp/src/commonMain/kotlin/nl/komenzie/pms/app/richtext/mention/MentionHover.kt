package nl.komenzie.pms.app.richtext.mention

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntRect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

/** A mention under the mouse: who, and the box of its text on that line. */
internal data class HoveredMention(
    val userId: Uuid,
    val box: IntRect,
)

/**
 * When to show the card for a mention, like a tooltip: after resting on the name a moment (so
 * moving the mouse across text doesn't flash cards), and still while the pointer moves over to
 * the card, so its link can be clicked.
 */
internal class MentionHover(
    private val scope: CoroutineScope,
) {
    var shown by mutableStateOf<HoveredMention?>(null)
        private set

    private var overText: HoveredMention? = null
    private var overCard = false
    private var pending: Job? = null

    fun overText(mention: HoveredMention?) {
        if (mention == overText) return
        overText = mention
        update()
    }

    fun overCard(over: Boolean) {
        overCard = over
        update()
    }

    fun dismiss() {
        pending?.cancel()
        overText = null
        overCard = false
        shown = null
    }

    private fun update() {
        pending?.cancel()
        val target = overText
        val current = shown
        when {
            // The same person (maybe another line of their name): keep the card, follow the text.
            target != null && current != null && target.userId == current.userId -> shown = target

            target != null -> pending = after(if (current == null) OPEN_DELAY else SWITCH_DELAY) { shown = target }

            overCard || current == null -> Unit

            else -> pending = after(CLOSE_DELAY) { shown = null }
        }
    }

    private fun after(
        milliseconds: Int,
        block: () -> Unit,
    ) = scope.launch {
        delay(milliseconds.milliseconds)
        block()
    }

    private companion object {
        const val OPEN_DELAY = 400
        const val SWITCH_DELAY = 200
        const val CLOSE_DELAY = 250
    }
}
