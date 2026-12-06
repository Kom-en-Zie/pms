package nl.komenzie.pms.app.tasks.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import nl.komenzie.pms.app.designsystem.button.IconButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.accentOnBlack
import nl.komenzie.pms.app.designsystem.foundation.gradientContent
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.theme.Brand
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.task_unwatch
import nl.komenzie.pms.app.resources.task_watch
import org.jetbrains.compose.resources.stringResource

/**
 * Follows the task, or stops following it. Followed, the eye is the accent gradient, which always
 * sits on black: the page in the dark theme, a black button in the light theme. Otherwise it's a
 * greyed-out eye with a stripe through it.
 */
@Composable
internal fun WatchButton(
    watching: Boolean,
    onToggle: () -> Unit,
) {
    val onBlack = watching && accentOnBlack()
    IconButton(onClick = onToggle) {
        Box(
            if (onBlack) Modifier.fillMaxSize().background(Brand.Black) else Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (watching) PmsIcons.Watch else PmsIcons.Unwatched,
                stringResource(if (watching) Res.string.task_unwatch else Res.string.task_watch),
                modifier = if (watching) Modifier.gradientContent() else Modifier,
                tint = if (watching) Brand.White else PmsTheme.colors.contentSubtle,
            )
        }
    }
}
