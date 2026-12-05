package nl.komenzie.pms.app.designsystem.button

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** A text-only (tertiary) button, for actions in dialogs, rows and toasts. */
@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) = Button(onClick, modifier, enabled, ButtonLevel.Tertiary, destructive, content)
