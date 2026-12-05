package nl.komenzie.pms.app.designsystem.input

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

@Composable
internal fun FieldDecoration(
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
