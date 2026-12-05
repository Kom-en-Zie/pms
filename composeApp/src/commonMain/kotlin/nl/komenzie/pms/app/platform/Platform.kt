package nl.komenzie.pms.app.platform

/**
 * The few things the shared UI needs from the platform. Each entry point (web now, Android/iOS
 * later) passes an implementation to `App()`.
 */
interface Platform {
    /** Base URL of the PMS server, e.g. `https://pms.example.org` (no trailing slash). */
    val serverUrl: String

    /** Leaves the app for a full-page navigation (used to start the Planning Center login). */
    fun navigateTo(url: String)

    /** A parameter of the URL the app was opened with (e.g. `login_error`), if any. */
    fun startParameter(name: String): String?

    /** Removes start parameters once handled, so a reload doesn't show them again. */
    fun clearStartParameters()
}
