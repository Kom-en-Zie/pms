package nl.komenzie.pms.app.platform

import kotlinx.coroutines.flow.StateFlow
import nl.komenzie.pms.app.designsystem.theme.ThemeMode

/**
 * The few things the shared UI needs from the platform. Each entry point (web now, Android/iOS
 * later) passes an implementation to `App()`.
 */
interface Platform {
    /** Base URL of the PMS server, e.g. `https://pms.example.org` (no trailing slash). */
    val serverUrl: String

    /** Leaves the app for a full-page navigation (used to start the Planning Center login). */
    fun navigateTo(url: String)

    /** Opens a URL next to the app (a new browser tab), e.g. to view a file. */
    fun openInNewTab(url: String)

    /** A parameter of the URL the app was opened with (e.g. `login_error`), if any. */
    fun startParameter(name: String): String?

    /** Removes start parameters once handled, so a reload doesn't show them again. */
    fun clearStartParameters()

    /** Lets the user choose files to upload. Empty when they cancel. */
    suspend fun pickFiles(): List<PickedFile>

    /** The platform's own back/forward history (the browser's), if it has one. */
    val history: AppHistory?

    /**
     * The colour theme chosen on this device (in the browser's local storage). Setting it also
     * matches what the platform draws around the app, such as the browser's bars.
     */
    var theme: ThemeMode

    /**
     * Whether the on-screen keyboard is open. The window has then shrunk to the space above it, so
     * the UI hides what only takes room while typing, such as the bottom navigation.
     */
    val keyboardOpen: StateFlow<Boolean>
}

class PickedFile(
    val name: String,
    val contentType: String,
    val bytes: ByteArray,
)

/**
 * Keeps in-app navigation in step with the platform's history, so the browser's back button and
 * links like `#/tasks/<id>` work. Locations are app paths such as `/tasks/<id>`.
 */
interface AppHistory {
    val currentLocation: String

    fun push(location: String)

    fun replace(location: String)

    /** Goes [steps] entries back, as one move (one location change). */
    fun back(steps: Int = 1)

    /** Called when the user goes back or forward with the platform's controls. */
    fun onLocationChanged(listener: (String) -> Unit)
}
