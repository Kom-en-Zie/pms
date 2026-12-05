package nl.komenzie.pms.app.designsystem.chip

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.icons.PmsIcons

/** Tractie's filter chip: filled with the content colour and a check mark when selected. */
@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    ChipLayout(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        selected = selected,
        leading = if (selected) ({ Icon(PmsIcons.Check, null, Modifier.size(16.dp)) }) else leadingIcon,
        trailing = null,
        label = label,
    )
}
