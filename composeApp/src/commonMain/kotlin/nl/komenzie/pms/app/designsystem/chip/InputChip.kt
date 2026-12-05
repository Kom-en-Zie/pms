package nl.komenzie.pms.app.designsystem.chip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A removable value (a person, a related task) as a chip with an avatar and a trailing icon. */
@Composable
fun InputChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    avatar: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    ChipLayout(
        onClick = onClick,
        modifier = modifier,
        enabled = true,
        selected = selected,
        leading = avatar,
        trailing = trailingIcon,
        label = label,
    )
}
