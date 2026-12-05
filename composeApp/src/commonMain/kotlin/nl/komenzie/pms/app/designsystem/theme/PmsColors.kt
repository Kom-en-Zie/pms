package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Colour roles, named after Tractie's semantic tokens (`color.background.*`, `color.content.*`, `color.border.*`). */
@Immutable
class PmsColors(
    val isDark: Boolean,
    /** The page. */
    val background: Color,
    /** Behind tiles and in wells (Tractie `elevated-sunken`). */
    val backgroundSunken: Color,
    /** Tiles and cards. */
    val elevated1: Color,
    /** Dialogs, menus and toasts. */
    val elevated2: Color,
    /** A quiet grey fill: chips, placeholders, selected segments (Tractie `emphasis.secondary`). */
    val emphasisSecondary: Color,
    /** The selected row or item. */
    val selected: Color,
    val overlay: Color,
    val input: Color,
    /** The navigation bar: always black, like the logo's disc. */
    val inverseBackground: Color,
    val inverseContent: Color,
    val inverseSubtle: Color,
    val inverseBorder: Color,
    val content: Color,
    /** Headings, labels and titles. */
    val contentEmphasis: Color,
    val contentSubtle: Color,
    val placeholder: Color,
    val border: Color,
    val borderSubtle: Color,
    val borderEmphasis: Color,
    val borderInput: Color,
    val borderInputHover: Color,
    val focus: Color,
    /** Solid controls (checked checkbox, slider): black in light, white in dark. */
    val interactive: Color,
    val onInteractive: Color,
    val error: Color,
    val errorSubtle: Color,
    val onError: Color,
    val success: Color,
    val successSubtle: Color,
    val warning: Color,
    val warningSubtle: Color,
    val info: Color,
    val infoSubtle: Color,
)

// Values from Tractie's neutral and status palettes; the brand roles are black and white instead of NS blue.
internal val LightColors =
    PmsColors(
        isDark = false,
        background = Color(0xFFFFFFFF),
        backgroundSunken = Color(0xFFF5F5F7),
        elevated1 = Color(0xFFFFFFFF),
        elevated2 = Color(0xFFFFFFFF),
        emphasisSecondary = Color(0xFFF0F1F3),
        selected = Color(0xFFEAEBEE),
        overlay = Color(0x8C00010D),
        input = Color(0xFFFFFFFF),
        inverseBackground = Brand.Black,
        inverseContent = Color(0xFFFFFFFF),
        inverseSubtle = Color(0xB3FFFFFF),
        inverseBorder = Color(0x29FFFFFF),
        content = Color(0xFF252528),
        contentEmphasis = Color(0xFF0D0E10),
        contentSubtle = Color(0x8C00010D),
        placeholder = Color(0x6D00010F),
        border = Color(0x1C060F2E),
        borderSubtle = Color(0x14060F2E),
        borderEmphasis = Color(0x3B00021B),
        borderInput = Color(0x6D00010F),
        borderInputHover = Color(0x8C00010D),
        focus = Color(0xFF0D0E10),
        interactive = Color(0xFF0D0E10),
        onInteractive = Color(0xFFFFFFFF),
        error = Color(0xFFCE092D),
        errorSubtle = Color(0xFFFCEAEB),
        onError = Color(0xFFFFFFFF),
        success = Color(0xFF3E7F67),
        successSubtle = Color(0xFFDAFBF0),
        warning = Color(0xFFF05C00),
        warningSubtle = Color(0xFFFBF1E7),
        info = Color(0xFF0062D1),
        infoSubtle = Color(0xFFEBF5FF),
    )

internal val DarkColors =
    PmsColors(
        isDark = true,
        background = Color(0xFF0D0E10),
        backgroundSunken = Color(0xFF000000),
        elevated1 = Color(0xFF191A1C),
        elevated2 = Color(0xFF252528),
        emphasisSecondary = Color(0xFF333438),
        selected = Color(0x29FFFFFF),
        overlay = Color(0xA6000000),
        input = Color(0xFF000000),
        inverseBackground = Brand.Black,
        inverseContent = Color(0xFFFFFFFF),
        inverseSubtle = Color(0xB3FFFFFF),
        inverseBorder = Color(0x1CFFFFFF),
        content = Color(0xFFD6D7DC),
        contentEmphasis = Color(0xFFFFFFFF),
        contentSubtle = Color(0x91FFFFFF),
        placeholder = Color(0x6DFFFFFF),
        border = Color(0x29FFFFFF),
        borderSubtle = Color(0x1CFFFFFF),
        borderEmphasis = Color(0x52FFFFFF),
        borderInput = Color(0x6DFFFFFF),
        borderInputHover = Color(0x91FFFFFF),
        focus = Brand.Gold,
        interactive = Brand.White,
        onInteractive = Brand.OnGradient,
        error = Color(0xFFFF9496),
        errorSubtle = Color(0x1CFFFFFF),
        onError = Color(0xFF0D0E10),
        success = Color(0xFF4ECDA6),
        successSubtle = Color(0x1CFFFFFF),
        warning = Color(0xFFFF9544),
        warningSubtle = Color(0x1CFFFFFF),
        info = Color(0xFF5D9FEA),
        infoSubtle = Color(0x1CFFFFFF),
    )
