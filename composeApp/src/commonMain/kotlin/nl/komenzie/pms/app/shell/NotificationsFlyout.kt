package nl.komenzie.pms.app.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.foundation.VerticalDivider
import nl.komenzie.pms.app.designsystem.foundation.elevation
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.notifications.NotificationsPanel

/** The notifications beside the screen on expanded widths, like a task beside its list. */
@Composable
internal fun RowScope.DockedNotifications(
    open: Boolean,
    onClose: () -> Unit,
) {
    AnimatedVisibility(
        open,
        enter = expandHorizontally(Motion.normal(), expandFrom = Alignment.Start) + fadeIn(Motion.normal()),
        exit = shrinkHorizontally(Motion.fast(), shrinkTowards = Alignment.Start) + fadeOut(Motion.fast()),
    ) {
        Row(Modifier.fillMaxHeight()) {
            VerticalDivider()
            NotificationsPanel(onClose, onOpened = {}, Modifier.width(400.dp).fillMaxHeight())
        }
    }
}

/** The notifications sliding in over the screen on narrower windows, closing when one is opened. */
@Composable
internal fun BoxScope.OverlayNotifications(
    open: Boolean,
    onClose: () -> Unit,
) {
    androidx.compose.animation.AnimatedVisibility(open, enter = fadeIn(Motion.normal()), exit = fadeOut(Motion.fast())) {
        Box(
            Modifier
                .fillMaxSize()
                .background(PmsTheme.colors.overlay)
                .clickable(interactionSource = null, indication = null, onClick = onClose),
        )
    }
    androidx.compose.animation.AnimatedVisibility(
        open,
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        enter = slideInHorizontally(Motion.normal()) { it } + fadeIn(Motion.normal()),
        exit = slideOutHorizontally(Motion.fast()) { it } + fadeOut(Motion.fast()),
    ) {
        NotificationsPanel(
            onClose,
            onOpened = onClose,
            Modifier
                .fillMaxHeight()
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .elevation(8.dp, RectangleShape),
        )
    }
}
