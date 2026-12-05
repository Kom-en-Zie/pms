package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.input.SegmentedControl
import nl.komenzie.pms.app.designsystem.layout.ReadableWidth
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.ThemeMode
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_theme_hint
import nl.komenzie.pms.app.resources.theme_dark
import nl.komenzie.pms.app.resources.theme_light
import nl.komenzie.pms.app.resources.theme_system
import org.jetbrains.compose.resources.stringResource

/** Light, dark, or the system's setting (the default). */
@Composable
internal fun ThemePreference(
    theme: ThemeMode,
    onChange: (ThemeMode) -> Unit,
) {
    Column(Modifier.widthIn(max = ReadableWidth)) {
        SegmentedControl(ThemeMode.entries, theme, onChange) {
            Text(
                stringResource(
                    when (it) {
                        ThemeMode.SYSTEM -> Res.string.theme_system
                        ThemeMode.LIGHT -> Res.string.theme_light
                        ThemeMode.DARK -> Res.string.theme_dark
                    },
                ),
                maxLines = 1,
            )
        }
        Text(stringResource(Res.string.account_theme_hint), style = PmsTheme.type.caption, color = PmsTheme.colors.contentSubtle)
    }
}
