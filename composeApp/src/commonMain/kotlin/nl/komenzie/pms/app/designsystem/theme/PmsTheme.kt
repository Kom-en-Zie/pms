package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.window.core.layout.WindowSizeClass
import nl.komenzie.pms.app.designsystem.foundation.LocalFocusRingColor
import nl.komenzie.pms.app.designsystem.foundation.StateLayerIndication
import nl.komenzie.pms.app.designsystem.foundation.Text

private val LocalPmsColors = staticCompositionLocalOf { LightColors }

private val LocalPmsType = staticCompositionLocalOf { typeScale(false) }

private val Shapes = PmsShapes()

/** The colour content (text, icons) gets by default; set by surfaces. */
val LocalContentColor = compositionLocalOf { Color.Black }

/** The text style [Text] uses by default. */
val LocalTextStyle = compositionLocalOf { TextStyle.Default }

/** The theme's colours, type scale and shapes. */
object PmsTheme {
    val colors: PmsColors
        @Composable @ReadOnlyComposable
        get() = LocalPmsColors.current

    val type: PmsType
        @Composable @ReadOnlyComposable
        get() = LocalPmsType.current

    val shapes: PmsShapes get() = Shapes
}

/**
 * PMS theme: light or dark as [mode] says, by default following the system setting (dark matters
 * in a dimmed auditorium).
 */
@Composable
fun PmsTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark =
        when (mode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val colors = if (dark) DarkColors else LightColors
    val wide = currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val type = typeScale(wide)
    CompositionLocalProvider(
        LocalPmsColors provides colors,
        LocalPmsType provides type,
        LocalContentColor provides colors.content,
        LocalTextStyle provides type.body,
        LocalIndication provides StateLayerIndication,
        LocalFocusRingColor provides colors.focus,
        LocalTextSelectionColors provides
            TextSelectionColors(handleColor = colors.interactive, backgroundColor = Brand.Gold.copy(alpha = 0.45f)),
        content = content,
    )
}
