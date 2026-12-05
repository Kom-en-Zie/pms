package nl.komenzie.pms.app.designsystem.foundation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

// The accent of the app is the logo's gold-to-white gradient, and like on the logo it always sits
// on black: in the light theme accents are black shapes with gradient icons and text (the logo
// itself); in the dark theme the page is already black, so the gradient fills the shape and its
// content is black. Never a flat gold. Where Tractie uses its interactive blue (primary buttons,
// the selected navigation item), PMS uses this accent.

/** Whether accents are black shapes with gradient content (light theme) instead of gradient fills. */
@Composable
fun accentOnBlack(): Boolean = !PmsTheme.colors.isDark

/** Colours what this draws (icons, text) with the gradient, by [amount] (0 = untouched). */
fun Modifier.gradientContent(amount: Float = 1f): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            if (amount > 0f) drawRect(Brand.gradient, blendMode = BlendMode.SrcAtop, alpha = amount)
        }
