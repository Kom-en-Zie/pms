package nl.komenzie.pms.app.designsystem.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.LocalTextStyle
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * A field that looks like plain text until hovered or focused, for editing in place (a task
 * title). Shows a quiet fill while editing.
 */
@Composable
fun InlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val colors = PmsTheme.colors
    val fill by animateColorAsState(
        when {
            focused -> colors.emphasisSecondary
            hovered && enabled -> colors.emphasisSecondary.copy(alpha = 0.6f)
            else -> Color.Transparent
        },
        Motion.fast(),
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.hoverable(interactions),
        enabled = enabled,
        textStyle = textStyle.merge(TextStyle(color = colors.contentEmphasis)),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.contentEmphasis),
        decorationBox = { inner ->
            Box(
                Modifier
                    .background(fill, PmsTheme.shapes.medium)
                    .border(if (focused) 2.dp else 0.dp, if (focused) colors.focus else Color.Transparent, PmsTheme.shapes.medium)
                    .padding(horizontal = Space.S, vertical = Space.XS),
            ) { inner() }
        },
    )
}
