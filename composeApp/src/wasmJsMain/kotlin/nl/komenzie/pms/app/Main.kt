package nl.komenzie.pms.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.window
import nl.komenzie.pms.app.platform.Platform
import org.w3c.dom.url.URLSearchParams

/** The browser: the API is on the same origin as the page (nginx / webpack dev proxy). */
private object BrowserPlatform : Platform {
    override val serverUrl: String get() = window.location.origin

    override fun navigateTo(url: String) {
        window.location.href = url
    }

    override fun startParameter(name: String): String? = URLSearchParams(window.location.search.toJsString()).get(name)

    override fun clearStartParameters() {
        window.history.replaceState(null, "", window.location.pathname)
    }
}

/** Web entry point: mounts the shared [App] into the page. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        App(BrowserPlatform)
    }
}
