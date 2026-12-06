package nl.komenzie.pms.app.designsystem.layout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.section_collapse
import nl.komenzie.pms.app.resources.section_expand
import org.jetbrains.compose.resources.stringResource

/**
 * A [SectionHeader] that folds its [content] away: tap the heading to open or close it. [summary]
 * (e.g. "2/5") stays visible when closed; [trailing] actions work either way.
 */
@Composable
fun CollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    trailing: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, Motion.fast())
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .padding(top = Space.M)
                .bleed(Space.S)
                .fillMaxWidth()
                .clip(PmsTheme.shapes.small)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(if (expanded) Res.string.section_collapse else Res.string.section_expand),
                    onClick = onToggle,
                ).heightIn(min = 48.dp)
                .padding(horizontal = Space.S),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = PmsTheme.type.subheading, color = PmsTheme.colors.contentEmphasis)
            if (summary != null) {
                Spacer(Modifier.width(Space.S))
                Text(summary, style = PmsTheme.type.body, color = PmsTheme.colors.contentSubtle)
            }
            Spacer(Modifier.width(Space.XS))
            Icon(PmsIcons.ExpandMore, null, Modifier.size(18.dp).rotate(rotation), tint = PmsTheme.colors.contentSubtle)
            Spacer(Modifier.weight(1f))
            trailing()
        }
        AnimatedVisibility(
            expanded,
            enter = expandVertically(Motion.fast()) + fadeIn(Motion.fast()),
            exit = shrinkVertically(Motion.fast()) + fadeOut(Motion.fast()),
        ) {
            Column(Modifier.padding(top = Space.XS)) { content() }
        }
    }
}

/** Widens the element by [by] on both sides, so the hover tint has room while the text stays aligned. */
private fun Modifier.bleed(by: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = by.roundToPx() * 2
        val placeable = measurable.measure(constraints.offset(horizontal = extra))
        layout((placeable.width - extra).coerceAtLeast(0), placeable.height) { placeable.place(-extra / 2, 0) }
    }
