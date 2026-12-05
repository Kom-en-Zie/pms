package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.foundation.layout.width
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.Space

/** Text and forms stay readable on wide screens. */
val ReadableWidth = 760.dp

/** Whether the window is at least medium width (≥ 600 dp): wider page margins, larger type. */
@Composable
fun isWide(): Boolean = currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/** The page margin, shared by headers and content so they line up. */
@Composable
fun pageMargin(): Dp = Space.L

/** Wide enough to show a list and a task side by side. */
@Composable
fun isExpanded(): Boolean =
    currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
