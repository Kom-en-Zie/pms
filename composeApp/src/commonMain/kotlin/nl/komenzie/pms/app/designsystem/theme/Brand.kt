package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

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
