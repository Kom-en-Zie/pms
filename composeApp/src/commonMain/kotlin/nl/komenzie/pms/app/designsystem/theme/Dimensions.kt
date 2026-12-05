package nl.komenzie.pms.app.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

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
