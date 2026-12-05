package nl.komenzie.pms.app.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import nl.komenzie.pms.app.data.Load
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_back
import nl.komenzie.pms.app.resources.action_close
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.error_server_unreachable
import org.jetbrains.compose.resources.stringResource

/** Text and forms stay readable on wide screens. */
val ReadableWidth = 760.dp

/** Whether the window is at least medium width (≥ 600 dp): wider page margins, larger type. */
@Composable
fun isWide(): Boolean = currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/** The page margin, shared by headers and content so they line up. */
@Composable
fun pageMargin(): Dp = Space.L

/** A screen: its header, the content, and an optional floating action at the bottom right. */
@Composable
fun Scaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    floatingActionButton: (@Composable () -> Unit)? = null,
    containerColor: Color = PmsTheme.colors.background,
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(modifier.fillMaxSize().background(containerColor)) {
        Column(Modifier.fillMaxSize()) {
            topBar()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                content(PaddingValues(bottom = if (floatingActionButton != null) 80.dp else 0.dp))
            }
        }
        if (floatingActionButton != null) {
            Box(Modifier.align(Alignment.BottomEnd).padding(Space.L)) { floatingActionButton() }
        }
    }
}

/** The header of a detail screen: back, a bold title (with an optional subtitle) and actions. */
@Composable
fun PmsTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable () -> Unit = {},
) {
    val colors = PmsTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .drawBehind { drawRect(colors.borderSubtle, Offset(0f, size.height - 1.dp.toPx())) }
            .padding(start = if (onBack != null) Space.XS else pageMargin(), end = Space.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(PmsIcons.Back, stringResource(Res.string.action_back)) }
            Spacer(Modifier.width(Space.XS))
        }
        Column(Modifier.weight(1f).padding(vertical = Space.S)) {
            Text(title, style = PmsTheme.type.subheading, color = colors.contentEmphasis, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = PmsTheme.type.caption, color = colors.contentSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

/** Tractie's page header for a top-level screen: a large bold title with the actions beside it. */
@Composable
fun PmsCenteredTopBar(
    title: String,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = pageMargin(), end = Space.XS, top = Space.L, bottom = Space.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = PmsTheme.type.title,
            color = PmsTheme.colors.contentEmphasis,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

/** Tractie's section header: a bold heading for a group of content, with optional actions. */
@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = Space.XL, bottom = Space.S), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = PmsTheme.type.subheading, color = PmsTheme.colors.contentEmphasis, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Tractie's tile: a white block with a thin border and 12 dp corners; clickable when [onClick] is set. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = PmsTheme.colors
    val shape = PmsTheme.shapes.large
    val fill by animateColorAsState(if (selected) colors.selected else colors.elevated1, Motion.fast())
    Column(
        modifier
            .clip(shape)
            .background(fill)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.contentEmphasis else colors.border, shape)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}

/** Tractie's tabs: 14 sp labels 24 dp apart; the selected one is bold with a bar underneath. */
@Composable
fun PrimaryScrollableTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Dp = pageMargin(),
    tabs: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    Box(modifier.fillMaxWidth().drawBehind { drawRect(colors.border, Offset(0f, size.height - 1.dp.toPx())) }) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = edgePadding),
            horizontalArrangement = Arrangement.spacedBy(Space.XL),
        ) { tabs() }
    }
}

@Composable
fun Tab(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val bar by animateFloatAsState(if (selected) 1f else 0f, Motion.fast())
    val color by animateColorAsState(if (selected) colors.contentEmphasis else colors.contentSubtle, Motion.fast())
    val brush = if (colors.isDark) Brand.horizontalGradient else SolidColor(colors.contentEmphasis)
    CompositionLocalProvider(LocalContentColor provides color) {
        Box(
            modifier
                .clickable(role = Role.Tab, onClick = onClick)
                .heightIn(min = 48.dp)
                .drawBehind {
                    if (bar > 0f) {
                        val height = 2.dp.toPx()
                        drawRect(brush, Offset(0f, size.height - height), Size(size.width, height), alpha = bar)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            ProvideTextStyle(if (selected) PmsTheme.type.label else PmsTheme.type.bodySmall) { text() }
        }
    }
}

/** Tractie's loader: a turning arc. */
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp,
) {
    val colors = PmsTheme.colors
    val turn by rememberInfiniteTransition().animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.size(24.dp)) {
        val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
        val inset = strokeWidth.toPx() / 2
        val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
        drawArc(colors.border, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
        drawArc(colors.contentEmphasis, turn, 100f, false, Offset(inset, inset), arcSize, style = stroke)
    }
}

/** A thin bar that shows something is busy (an upload). */
@Composable
fun LinearProgressIndicator(modifier: Modifier = Modifier) {
    val colors = PmsTheme.colors
    val position by rememberInfiniteTransition().animateFloat(
        -0.4f,
        1f,
        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
    )
    Canvas(modifier.fillMaxWidth().height(2.dp)) {
        drawRect(colors.border)
        val start = (position * size.width).coerceAtLeast(0f)
        val end = ((position + 0.4f) * size.width).coerceAtMost(size.width)
        if (end > start) drawRect(colors.contentEmphasis, Offset(start, 0f), Size(end - start, size.height))
    }
}

/**
 * Shows loading, error or content. Switching is a quick cross-fade; once content is shown, later
 * refreshes update it in place without flashing back to a spinner.
 */
@Composable
fun <T> LoadContent(
    load: Load<T>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = load,
        contentKey = { it::class },
        transitionSpec = { fadeIn(Motion.fast()) togetherWith fadeOut(Motion.fast()) },
        modifier = modifier,
    ) { state ->
        when (state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is Load.Failed -> ErrorState(onRetry)
            is Load.Ready -> content(state.value)
        }
    }
}

@Composable
fun ErrorState(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(Space.XL),
        verticalArrangement = Arrangement.spacedBy(Space.M, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        InlineMessage(stringResource(Res.string.error_server_unreachable), MessageKind.Error, Modifier.widthIn(max = 480.dp))
        OutlinedButton(onClick = onRetry) { Text(stringResource(Res.string.action_retry)) }
    }
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().padding(vertical = Space.XXL, horizontal = Space.XL), contentAlignment = Alignment.Center) {
        Text(text, style = PmsTheme.type.body, color = PmsTheme.colors.contentSubtle, textAlign = TextAlign.Center)
    }
}

enum class MessageKind { Info, Success, Warning, Error }

/** Tractie's inline message: a tinted block with a coloured edge and an icon. */
@Composable
fun InlineMessage(
    text: String,
    kind: MessageKind,
    modifier: Modifier = Modifier,
) {
    val colors = PmsTheme.colors
    val (accent, fill, icon) =
        when (kind) {
            MessageKind.Info -> Triple(colors.info, colors.infoSubtle, PmsIcons.Info)
            MessageKind.Success -> Triple(colors.success, colors.successSubtle, PmsIcons.Success)
            MessageKind.Warning -> Triple(colors.warning, colors.warningSubtle, PmsIcons.Warning)
            MessageKind.Error -> Triple(colors.error, colors.errorSubtle, PmsIcons.Error)
        }
    Row(
        modifier
            .clip(PmsTheme.shapes.medium)
            .background(fill)
            .drawBehind { drawRect(accent, size = Size(4.dp.toPx(), size.height)) }
            .padding(start = Space.L, end = Space.L, top = Space.M, bottom = Space.M),
        horizontalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = accent)
        Text(text, style = PmsTheme.type.bodySmall, color = colors.content)
    }
}

/** Tractie's tag: a small pill with a coloured dot, e.g. a stage. */
@Composable
fun Tag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = PmsTheme.colors
    val tint by animateColorAsState(color, Motion.fast())
    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Row(
            modifier
                .clip(PmsTheme.shapes.pill)
                .background(tint.copy(alpha = if (colors.isDark) 0.26f else 0.14f))
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(horizontal = Space.S, vertical = Space.XXS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
            Spacer(Modifier.width(6.dp))
            Text(text, style = PmsTheme.type.caption, maxLines = 1)
        }
    }
}

/** A count on an icon (unread notifications): the accent gradient with black numbers. */
@Composable
fun Badge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .heightIn(min = 16.dp)
            .widthIn(min = 16.dp)
            .clip(PmsTheme.shapes.pill)
            .background(Brand.gradient)
            .padding(horizontal = Space.XS),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count >
                99
            ) {
                "99+"
            } else {
                count.toString()
            },
            style = PmsTheme.type.caption,
            color = Brand.OnGradient,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Tractie's side panel: a titled panel at the side of the screen, with actions and a close
 * button in its header. Escape closes it.
 */
@Composable
fun SidePanel(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = PmsTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    // The panel sets its own content colour: it may be opened from the black navigation bar.
    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Column(
            modifier
                .background(colors.elevated1)
                .onEscape(onClose)
                .focusRequester(focus)
                .focusable(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .drawBehind { drawRect(colors.borderSubtle, Offset(0f, size.height - 1.dp.toPx())) }
                    .padding(start = Space.L, end = Space.XS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = PmsTheme.type.heading, color = colors.contentEmphasis, modifier = Modifier.weight(1f), maxLines = 1)
                actions()
                IconButton(onClick = onClose) { Icon(PmsIcons.Close, stringResource(Res.string.action_close)) }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}
