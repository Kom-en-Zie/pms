package nl.komenzie.pms.app.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.komenzie.pms.app.designsystem.foundation.Text

/** Initials in a coloured circle; the colour is stable per person. */
@Composable
fun Avatar(
    name: String,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
) {
    // Muted tones that sit quietly next to the black, white and gold; white initials stay readable on each.
    val palette = listOf(0xFF3F5A6B, 0xFF5E6B45, 0xFF8A4B38, 0xFF6B4E71, 0xFF2F6B5E, 0xFF4B5584, 0xFF7A3E4E, 0xFF4A4A48)
    val color = Color(palette[(name.hashCode() and 0x7fffffff) % palette.size])
    val initials =
        name
            .split(' ', '-')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
    Box(modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(initials, color = Color.White, fontSize = (size.value * 0.4f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
