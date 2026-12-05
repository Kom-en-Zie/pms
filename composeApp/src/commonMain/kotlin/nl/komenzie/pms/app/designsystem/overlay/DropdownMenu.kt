package nl.komenzie.pms.app.designsystem.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.foundation.ProvideTextStyle
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.theme.LocalContentColor
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space

/**
 * A menu below (or, without room, above) the element it belongs to: Tractie's popover with
 * 6 dp corners, a thin border and `shadow.elevated-2`.
 */
@Composable
fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val colors = PmsTheme.colors
    val gap = with(LocalDensity.current) { Space.XS.roundToPx() }
    val provider = remember(gap) { MenuPositionProvider(gap) }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = properties) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(shown, enter = fadeIn(Motion.fast()) + scaleIn(Motion.fast(), initialScale = 0.97f)) {
            CompositionLocalProvider(LocalContentColor provides colors.content) {
                Column(
                    modifier
                        .padding(Space.XS)
                        .elevation(8.dp, PmsTheme.shapes.medium)
                        .background(colors.elevated2, PmsTheme.shapes.medium)
                        .border(1.dp, colors.borderSubtle, PmsTheme.shapes.medium)
                        .width(IntrinsicSize.Max)
                        .widthIn(min = 200.dp, max = 360.dp)
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Space.XS),
                    content = content,
                )
            }
        }
    }
}

/**
 * A row in a [DropdownMenu]: 40 dp high, an optional icon before and after the text. [selected]
 * marks the row the keyboard is on, in menus driven from a text field.
 */
@Composable
fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
) {
    val colors = PmsTheme.colors
    CompositionLocalProvider(LocalContentColor provides if (enabled) colors.content else colors.placeholder) {
        Row(
            modifier
                .fillMaxWidth()
                .background(if (selected) colors.selected else Color.Transparent)
                .semantics { this.selected = selected }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 40.dp)
                .padding(horizontal = Space.M),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.M),
        ) {
            if (leadingIcon != null) {
                CompositionLocalProvider(LocalContentColor provides if (enabled) colors.contentSubtle else colors.placeholder) {
                    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) { leadingIcon() }
                }
            }
            Box(Modifier.weight(1f)) { ProvideTextStyle(PmsTheme.type.body) { text() } }
            if (trailingIcon != null) trailingIcon()
        }
    }
}

private class MenuPositionProvider(
    private val gap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        var x = anchorBounds.left
        if (x + popupContentSize.width > windowSize.width) x = anchorBounds.right - popupContentSize.width
        x = x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        var y = anchorBounds.bottom + gap
        if (y + popupContentSize.height > windowSize.height) y = anchorBounds.top - popupContentSize.height - gap
        y = y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}
