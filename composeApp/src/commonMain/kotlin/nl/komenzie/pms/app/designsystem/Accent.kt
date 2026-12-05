package nl.komenzie.pms.app.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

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

/** A small dot marking something new: the gradient on black. */
@Composable
fun AccentDot(modifier: Modifier = Modifier) {
    if (accentOnBlack()) {
        Box(modifier.size(12.dp).background(Brand.Black, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(6.dp).background(Brand.gradient, CircleShape))
        }
    } else {
        Box(modifier.size(10.dp).background(Brand.gradient, CircleShape))
    }
}
