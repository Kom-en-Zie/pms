package nl.komenzie.pms.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.suspendCancellableCoroutine
import nl.komenzie.pms.app.platform.AppHistory
import nl.komenzie.pms.app.platform.PickedFile
import nl.komenzie.pms.app.platform.Platform
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.url.URLSearchParams
import org.w3c.files.File
import org.w3c.files.FileReader
import org.w3c.files.get
import kotlin.coroutines.resume

/** The browser: the API is on the same origin as the page (nginx / webpack dev proxy). */
private object BrowserPlatform : Platform {
    override val serverUrl: String get() = window.location.origin

    override fun navigateTo(url: String) {
        window.location.href = url
    }

    override fun openInNewTab(url: String) {
        window.open(url, "_blank")
    }

    override fun startParameter(name: String): String? = URLSearchParams(window.location.search.toJsString()).get(name)

    override fun clearStartParameters() {
        window.history.replaceState(null, "", window.location.pathname + window.location.hash)
    }

    override suspend fun pickFiles(): List<PickedFile> {
        val input = document.createElement("input") as HTMLInputElement
        input.type = "file"
        input.multiple = true
        input.style.display = "none"
        document.body?.appendChild(input)
        val files =
            suspendCancellableCoroutine { continuation ->
                var done = false

                fun finish(result: List<File>) {
                    if (done) return
                    done = true
                    input.remove()
                    continuation.resume(result)
                }
                input.addEventListener("change", { _ ->
                    val list = input.files
                    finish(if (list == null) emptyList() else (0 until list.length).mapNotNull { list[it] })
                })
                input.addEventListener("cancel", { _ -> finish(emptyList()) })
                input.click()
            }
        return files.map { PickedFile(it.name, it.type.ifBlank { "application/octet-stream" }, read(it)) }
    }

    private suspend fun read(file: File): ByteArray =
        suspendCancellableCoroutine { continuation ->
            val reader = FileReader()
            reader.onload = { _ ->
                val bytes = Int8Array(reader.result!!.unsafeCast<ArrayBuffer>())
                continuation.resume(ByteArray(bytes.length) { bytes[it] })
            }
            reader.onerror = { _ -> continuation.resume(ByteArray(0)) }
            reader.readAsArrayBuffer(file)
        }

    override val history: AppHistory =
        object : AppHistory {
            override val currentLocation: String get() = window.location.hash.removePrefix("#")

            override fun push(location: String) {
                if (location != currentLocation) window.history.pushState(null, "", "#$location")
            }

            override fun replace(location: String) {
                window.history.replaceState(null, "", "#$location")
            }

            override fun back(steps: Int) {
                window.history.go(-steps)
            }

            override fun onLocationChanged(listener: (String) -> Unit) {
                window.addEventListener("popstate", { _ -> listener(currentLocation) })
            }
        }
}

/** Web entry point: mounts the shared [App] into the page. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        App(BrowserPlatform)
    }
}
