package nl.komenzie.pms.app.designsystem.chip

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Tractie's action chip: a 32 dp pill with a border, for a value that opens a picker. */
@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    ChipLayout(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        selected = false,
        leading = leadingIcon,
        trailing = trailingIcon,
        label = label,
    )
}
