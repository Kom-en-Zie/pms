package nl.komenzie.pms.app.designsystem.input

import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.theme.LocalTextStyle
import nl.komenzie.pms.app.designsystem.theme.PmsTheme

// Tractie's form controls: a bold label above a 40 dp field with a 1 dp border (2 dp in the focus
// colour while typing), help or error text below; checkboxes, toggles and chips.

/** A text field in Tractie's style. [label] goes above the field, [supportingText] below it. */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
) {
    val interactions = remember { MutableInteractionSource() }
    val colors = PmsTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.hoverable(interactions),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.merge(TextStyle(color = if (enabled) colors.content else colors.contentSubtle)),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.contentEmphasis),
        decorationBox = { inner ->
            FieldDecoration(
                value.isEmpty(),
                enabled,
                isError,
                singleLine,
                interactions,
                label,
                placeholder,
                leadingIcon,
                trailingIcon,
                prefix,
                supportingText,
                inner,
            )
        },
    )
}

/** The same field for text with a selection, e.g. to insert mentions at the cursor. */
@Composable
fun OutlinedTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
) {
    val interactions = remember { MutableInteractionSource() }
    val colors = PmsTheme.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.hoverable(interactions),
        enabled = enabled,
        textStyle = textStyle.merge(TextStyle(color = if (enabled) colors.content else colors.contentSubtle)),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        visualTransformation = visualTransformation,
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.contentEmphasis),
        decorationBox = { inner ->
            FieldDecoration(
                value.text.isEmpty(),
                enabled,
                isError,
                singleLine,
                interactions,
                label,
                placeholder,
                leadingIcon,
                trailingIcon,
                null,
                supportingText,
                inner,
            )
        },
    )
}
