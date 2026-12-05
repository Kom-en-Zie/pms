package nl.komenzie.pms.app.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.Avatar
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.person_inactive
import nl.komenzie.pms.app.resources.person_you
import org.jetbrains.compose.resources.stringResource

/** Avatar, name and teams: the top of someone's card, and ([large]) of their profile. */
@Composable
internal fun PersonHeader(
    name: String,
    isMe: Boolean,
    isActive: Boolean,
    teams: List<String>,
    large: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PmsTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Avatar(name, if (large) 56.dp else 40.dp)
        Spacer(Modifier.width(if (large) Space.L else Space.M))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val you = stringResource(Res.string.person_you)
            Text(
                buildAnnotatedString {
                    append(name)
                    if (isMe) withStyle(SpanStyle(color = colors.contentSubtle, fontWeight = FontWeight.Normal)) { append(" ($you)") }
                },
                style = if (large) PmsTheme.type.heading else PmsTheme.type.subheading,
                color = colors.contentEmphasis,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (teams.isNotEmpty()) {
                Text(
                    teams.joinToString(" · "),
                    style = PmsTheme.type.bodySmall,
                    color = colors.contentSubtle,
                    maxLines = if (large) 4 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!isActive) Text(stringResource(Res.string.person_inactive), style = PmsTheme.type.caption, color = colors.contentSubtle)
        }
    }
}
