package nl.komenzie.pms.app.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.app_name
import org.jetbrains.compose.resources.stringResource

/** The app name in the logo's gold-to-white gradient on a black disc, like the Kom en Zie logo. */
@Composable
internal fun BrandMark() {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Brand.Black)
            .border(1.dp, Brand.gradient, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(Res.string.app_name),
            style =
                PmsTheme.type.heading.copy(
                    brush = Brand.gradient,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
        )
    }
}
