package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.window.core.layout.WindowSizeClass
import nl.komenzie.pms.shared.workflow.StageCategory

/*
 * The PMS design system follows Tractie, the enterprise design system of the NS (docs/adr/0013):
 * its colour roles, type scale, spacing, radii and component anatomy. The brand on top is Kom en
 * Zie's own: black with the logo's gold-to-white gradient as the accent (see Accent.kt).
 */

/**
 * The colours of the Kom en Zie logo: figures in a gradient from gold (top) to white (bottom) on a
 * black disc. Measured from the logo on komenzie.nl. Gold is only ever used as this gradient.
 */
object Brand {
    val Black = Color(0xFF000000)

    /** Top of the gradient: the deepest gold in the logo. */
    val Gold = Color(0xFFE3C982)

    /** Bottom of the gradient. */
    val White = Color(0xFFFEFDFB)

    /** The logo's gradient, gold at the top to white at the bottom. */
    val gradient = Brush.verticalGradient(listOf(Gold, White))

    /** The gradient lying down, for thin horizontal marks on black (selected navigation). */
    val horizontalGradient = Brush.horizontalGradient(listOf(Gold, White))

    /** Content on the gradient: black, as on the logo's disc. */
    val OnGradient = Color(0xFF0D0E10)
}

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
private val LightColors =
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

private val DarkColors =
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

/** Text styles from Tractie's type scale (Roboto, line height 1.5), larger on wide screens. */
@Immutable
class PmsType(
    /** Page titles (Tractie size-xxxl, bold). */
    val title: TextStyle,
    /** Section headings and dialog titles (size-xl, bold). */
    val heading: TextStyle,
    /** Card and group titles (size-l, bold). */
    val subheading: TextStyle,
    /** Running text and list titles (size-m). */
    val body: TextStyle,
    /** Secondary text, metadata (size-s). */
    val bodySmall: TextStyle,
    /** Labels above fields, tabs and small headers (size-s, bold). */
    val label: TextStyle,
    /** Tags, badges and timestamps (size-xs). */
    val caption: TextStyle,
    /** Button text (size-m, bold). */
    val button: TextStyle,
)

private fun typeScale(wide: Boolean): PmsType {
    fun style(
        size: Int,
        weight: FontWeight = FontWeight.Normal,
        lineHeight: Double = 1.5,
    ) = TextStyle(fontSize = size.sp, fontWeight = weight, lineHeight = lineHeight.em)
    return PmsType(
        title = style(if (wide) 28 else 22, FontWeight.Bold, 1.25),
        heading = style(if (wide) 20 else 18, FontWeight.Bold, 1.3),
        subheading = style(if (wide) 18 else 16, FontWeight.Bold, 1.4),
        body = style(16),
        bodySmall = style(14),
        label = style(14, FontWeight.Bold),
        caption = style(12),
        button = style(16, FontWeight.Bold),
    )
}

/** Tractie's spacing scale (`spacing.spacer-*`): multiples of 4. */
object Space {
    val XXS = 2.dp
    val XS = 4.dp
    val S = 8.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
    val XXL = 32.dp
}

/** Tractie's corner radii (`border.radius-*`). */
object Radius {
    /** Buttons. */
    val S = 3.dp

    /** Inputs, menus, toasts. */
    val M = 6.dp

    /** Tiles and dialogs. */
    val L = 12.dp
}

@Immutable
class PmsShapes {
    val small = RoundedCornerShape(Radius.S)
    val medium = RoundedCornerShape(Radius.M)
    val large = RoundedCornerShape(Radius.L)
    val pill = RoundedCornerShape(50)
}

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

/** PMS theme: follows the system light/dark setting (dark matters in a dimmed auditorium). */
@Composable
fun PmsTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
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

/**
 * Motion: short and snappy, so nothing waits for an animation. Everything stays interactive while
 * animating; durations are kept well under the time it takes to aim for the next tap.
 */
object Motion {
    const val FAST = 120
    const val NORMAL = 180
    const val SLOW = 220

    fun <T> fast(): FiniteAnimationSpec<T> = tween(FAST, easing = FastOutSlowInEasing)

    fun <T> normal(): FiniteAnimationSpec<T> = tween(NORMAL, easing = FastOutSlowInEasing)

    /** For items moving to a new place in a list. */
    val placement = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold)
}

/** Colour of a stage tag: the stage's own colour, else one per category (Tractie's status colours). */
fun stageColor(
    color: String?,
    category: StageCategory,
): Color =
    parseHexColor(color) ?: when (category) {
        StageCategory.NOT_STARTED -> Color(0xFF75767C)
        StageCategory.IN_PROGRESS -> Color(0xFF0062D1)
        StageCategory.DONE -> Color(0xFF3E7F67)
        StageCategory.CANCELLED -> Color(0xFF919197)
    }

fun parseHexColor(hex: String?): Color? =
    hex
        ?.takeIf { it.length == 7 && it.startsWith("#") }
        ?.substring(1)
        ?.toLongOrNull(16)
        ?.let { Color(0xFF000000 or it) }
