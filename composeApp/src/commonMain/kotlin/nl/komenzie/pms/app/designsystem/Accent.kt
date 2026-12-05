package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

// The accent of the app is the logo's gold-to-white gradient, and like on the logo it always sits
// on black: in the light theme accents are black shapes with gradient icons and text (the logo
// itself); in the dark theme the page is already black, so the gradient fills the shape and its
// content is black. Never a flat gold.

/** Whether accents are black shapes with gradient content (light theme) instead of gradient fills. */
@Composable
fun accentOnBlack(): Boolean = MaterialTheme.colorScheme.surface.luminance() > 0.5f

/** Colours what this draws (icons, text) with the gradient, by [amount] (0 = untouched). */
fun Modifier.gradientContent(amount: Float = 1f): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            if (amount > 0f) drawRect(Brand.gradient, blendMode = BlendMode.SrcAtop, alpha = amount)
        }

/** The main action on a screen or in a dialog. */
@Composable
fun AccentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val onBlack = accentOnBlack()
    val disabled = MaterialTheme.colorScheme.onSurface
    val fill =
        when {
            !enabled -> SolidColor(disabled.copy(alpha = 0.12f))
            onBlack -> SolidColor(Brand.Black)
            else -> Brand.gradient
        }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ButtonDefaults.shape,
        color = Color.Transparent,
        contentColor = if (enabled) Brand.OnGradient else disabled.copy(alpha = 0.38f),
        modifier = modifier,
    ) {
        Row(
            Modifier
                .background(fill)
                .defaultMinSize(ButtonDefaults.MinWidth, ButtonDefaults.MinHeight)
                .padding(ButtonDefaults.ContentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                Row(
                    if (enabled && onBlack) Modifier.gradientContent() else Modifier,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

/** An extended floating action button in the accent. */
@Composable
fun AccentFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onBlack = accentOnBlack()
    val content = if (onBlack) Modifier.gradientContent() else Modifier
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        contentColor = Brand.OnGradient,
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Row(
            Modifier
                .background(if (onBlack) SolidColor(Brand.Black) else Brand.gradient)
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, content)
            Spacer(Modifier.width(12.dp))
            Text(text, content, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * The pill behind the selected navigation icon. Drawn around the icon without changing its size,
 * where Material draws its own (here transparent) indicator.
 */
@Composable
fun AccentIndicator(
    selected: Boolean,
    content: @Composable () -> Unit,
) {
    val onBlack = accentOnBlack()
    val shown by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    Box(
        Modifier.drawBehind {
            if (shown > 0f) {
                val width = 56.dp.toPx() * (0.6f + 0.4f * shown)
                val height = 32.dp.toPx()
                val topLeft = Offset((size.width - width) / 2, (size.height - height) / 2)
                val brush =
                    if (onBlack) {
                        SolidColor(Brand.Black)
                    } else {
                        Brush.verticalGradient(listOf(Brand.Gold, Brand.White), startY = topLeft.y, endY = topLeft.y + height)
                    }
                drawRoundRect(brush, topLeft, Size(width, height), CornerRadius(height / 2), alpha = shown)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(if (onBlack) Modifier.gradientContent(shown) else Modifier) { content() }
    }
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
