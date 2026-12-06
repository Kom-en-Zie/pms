package nl.komenzie.pms.app

import kotlinx.browser.window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tells when the on-screen keyboard is open. index.html has the browser shrink the page to the space
 * above the keyboard (`interactive-widget=resizes-content`); Compose then lays out in that space and
 * scrolls the focused field into view. A resize was the keyboard when the window got much shorter at
 * the same width while a text field has focus, unlike a desktop window or split screen being resized.
 */
internal object SoftKeyboard {
    private val state = MutableStateFlow(false)
    val open: StateFlow<Boolean> = state.asStateFlow()

    private var width = window.innerWidth

    /** The window's height without the keyboard, at this width. */
    private var fullHeight = window.innerHeight

    init {
        window.addEventListener("resize", { update() })
    }

    private fun update() {
        val height = window.innerHeight
        if (window.innerWidth != width) {
            // Turned (or resized sideways): the height without the keyboard isn't known yet, so
            // nothing changes until the keyboard opens or closes again.
            width = window.innerWidth
            fullHeight = height
            return
        }
        fullHeight = maxOf(fullHeight, height)
        state.value = fullHeight - height >= MIN_KEYBOARD_HEIGHT && isTyping()
    }
}

/** In CSS pixels; smaller changes are the browser's own bars appearing or hiding. */
private const val MIN_KEYBOARD_HEIGHT = 150

/** Whether a text field has focus: Compose types into a hidden textarea or input in its shadow root. */
private fun isTyping(): Boolean =
    js(
        """{
        let element = document.activeElement;
        while (element && element.shadowRoot && element.shadowRoot.activeElement) element = element.shadowRoot.activeElement;
        return !!element && (element.tagName === 'TEXTAREA' || element.tagName === 'INPUT');
    }""",
    )
