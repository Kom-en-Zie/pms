package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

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

@Composable
private fun FieldDecoration(
    empty: Boolean,
    enabled: Boolean,
    isError: Boolean,
    singleLine: Boolean,
    interactions: MutableInteractionSource,
    label: (@Composable () -> Unit)?,
    placeholder: (@Composable () -> Unit)?,
    leadingIcon: (@Composable () -> Unit)?,
    trailingIcon: (@Composable () -> Unit)?,
    prefix: (@Composable () -> Unit)?,
    supportingText: (@Composable () -> Unit)?,
    inner: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val type = PmsTheme.type
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        when {
            !enabled -> colors.border
            isError -> colors.error
            focused -> colors.focus
            hovered -> colors.borderInputHover
            else -> colors.borderInput
        },
        Motion.fast(),
    )
    val borderWidth by animateDpAsState(if (focused || isError) 2.dp else 1.dp, Motion.fast())
    val shape = PmsTheme.shapes.medium
    Column {
        if (label != null) {
            CompositionLocalProvider(LocalContentColor provides colors.contentEmphasis) {
                ProvideTextStyle(type.label) { Box(Modifier.padding(bottom = Space.XS)) { label() } }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .background(if (enabled) colors.input else colors.emphasisSecondary, shape)
                .border(borderWidth, borderColor, shape)
                .padding(horizontal = Space.M, vertical = Space.S),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Space.S),
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.contentSubtle) {
                if (leadingIcon != null) Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { leadingIcon() }
                if (prefix != null) ProvideTextStyle(type.body) { prefix() }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (empty && placeholder != null) {
                    CompositionLocalProvider(LocalContentColor provides colors.placeholder) {
                        ProvideTextStyle(type.body) { placeholder() }
                    }
                }
                inner()
            }
            if (trailingIcon != null) {
                CompositionLocalProvider(LocalContentColor provides colors.contentSubtle) { trailingIcon() }
            }
        }
        if (supportingText != null) {
            CompositionLocalProvider(LocalContentColor provides if (isError) colors.error else colors.contentSubtle) {
                ProvideTextStyle(type.bodySmall) {
                    Row(Modifier.padding(top = Space.XS), verticalAlignment = Alignment.CenterVertically) {
                        if (isError) {
                            Icon(PmsIcons.Error, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(Space.XS))
                        }
                        supportingText()
                    }
                }
            }
        }
    }
}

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

/** Tractie's checkbox: a 20 dp box with 3 dp corners, filled black (white in dark mode) when checked. */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PmsTheme.colors
    val fill by animateColorAsState(
        when {
            !checked -> colors.input
            enabled -> colors.interactive
            else -> colors.borderInput
        },
        Motion.fast(),
    )
    val border by animateColorAsState(
        when {
            !enabled -> colors.border
            checked -> colors.interactive
            else -> colors.borderInput
        },
        Motion.fast(),
    )
    val toggle =
        if (onCheckedChange != null) {
            Modifier.toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
        } else {
            Modifier
        }
    Box(
        modifier
            .minimumTouchTarget()
            .size(40.dp)
            .clip(PmsTheme.shapes.medium)
            .then(toggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .background(fill, PmsTheme.shapes.small)
                .border(1.5.dp, border, PmsTheme.shapes.small),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(checked, enter = scaleIn(Motion.fast()) + fadeIn(Motion.fast()), exit = fadeOut(Motion.fast())) {
                Icon(PmsIcons.Check, null, Modifier.size(16.dp), tint = colors.onInteractive)
            }
        }
    }
}

/**
 * Tractie's toggle: a 40 × 20 switch. On, it shows the accent: a gradient knob on black (light
 * theme) or a black knob on the gradient (dark theme).
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = PmsTheme.colors
    val onBlack = accentOnBlack()
    val knobOffset by animateDpAsState(if (checked) 20.dp else 0.dp, Motion.fast())
    val offTrack = if (colors.isDark) Color(0xFF75767C) else Color(0xFF919197)
    val toggle =
        if (onCheckedChange != null) {
            Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
        } else {
            Modifier
        }
    Box(
        modifier
            .minimumTouchTarget()
            .clip(PmsTheme.shapes.medium)
            .then(toggle)
            .padding(Space.XS),
        contentAlignment = Alignment.Center,
    ) {
        val track =
            when {
                !checked -> SolidColor(if (enabled) offTrack else colors.border)
                onBlack -> SolidColor(if (enabled) Brand.Black else colors.borderInput)
                else -> if (enabled) Brand.gradient else SolidColor(colors.borderInput)
            }
        Box(
            Modifier
                .size(40.dp, 20.dp)
                .clip(CircleShape)
                .background(track),
        ) {
            val knob =
                when {
                    !checked -> SolidColor(Color.White)
                    onBlack -> Brand.gradient
                    else -> SolidColor(Brand.OnGradient)
                }
            Box(
                Modifier
                    .offset(x = knobOffset + 2.dp, y = 2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(knob),
            )
        }
    }
}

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

@Composable
private fun ChipLayout(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    selected: Boolean,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    label: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val shape = PmsTheme.shapes.pill
    val content =
        when {
            !enabled -> colors.placeholder
            selected -> colors.onInteractive
            else -> colors.content
        }
    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier
                .clip(shape)
                .background(if (selected) colors.interactive else Color.Transparent)
                .border(1.dp, if (selected) colors.interactive else colors.borderEmphasis, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 32.dp)
                .padding(start = if (leading != null) Space.S else Space.M, end = if (trailing != null) Space.S else Space.M),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProvideTextStyle(PmsTheme.type.bodySmall) {
                if (leading != null) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { leading() }
                label()
                if (trailing != null) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { trailing() }
            }
        }
    }
}
