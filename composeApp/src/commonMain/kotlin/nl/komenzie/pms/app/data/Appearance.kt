package nl.komenzie.pms.app.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import nl.komenzie.pms.app.designsystem.theme.ThemeMode
import nl.komenzie.pms.app.platform.Platform

/**
 * The colour theme chosen on this device. The platform keeps it, so it applies from the first
 * frame, the login screen included, and can differ per device (a phone in a dimmed auditorium).
 */
@Stable
class Appearance(
    private val platform: Platform,
) {
    var theme by mutableStateOf(platform.theme)
        private set

    fun choose(theme: ThemeMode) {
        this.theme = theme
        platform.theme = theme
    }
}
