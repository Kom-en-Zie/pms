package nl.komenzie.pms.app.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.designsystem.button.Button
import nl.komenzie.pms.app.designsystem.button.OutlinedButton
import nl.komenzie.pms.app.designsystem.feedback.InlineMessage
import nl.komenzie.pms.app.designsystem.feedback.MessageKind
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.layout.Card
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.designsystem.theme.Space
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.app_tagline
import nl.komenzie.pms.app.resources.login_developer
import nl.komenzie.pms.app.resources.login_developer_hint
import nl.komenzie.pms.app.resources.login_error_generic
import nl.komenzie.pms.app.resources.login_error_no_access
import nl.komenzie.pms.app.resources.login_error_wrong_organization
import nl.komenzie.pms.app.resources.login_planning_center
import nl.komenzie.pms.app.resources.login_title
import nl.komenzie.pms.app.resources.login_unavailable
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginScreen(
    state: SessionState.LoggedOut,
    onPlanningCenter: () -> Unit,
    onDeveloper: () -> Unit,
) {
    // Tractie's form pattern: a tile on the sunken page, a bold heading, messages inline.
    Box(
        Modifier
            .fillMaxSize()
            .background(PmsTheme.colors.backgroundSunken)
            .safeContentPadding()
            .padding(Space.L),
        contentAlignment = Alignment.Center,
    ) {
        Card(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            Column(Modifier.padding(Space.XL), verticalArrangement = Arrangement.spacedBy(Space.L)) {
                BrandMark()
                Column(verticalArrangement = Arrangement.spacedBy(Space.XS)) {
                    Text(stringResource(Res.string.login_title), style = PmsTheme.type.title, color = PmsTheme.colors.contentEmphasis)
                    Text(stringResource(Res.string.app_tagline), style = PmsTheme.type.bodySmall, color = PmsTheme.colors.contentSubtle)
                }
                state.loginError?.let { code ->
                    val message =
                        when (code) {
                            "wrong_organization" -> Res.string.login_error_wrong_organization
                            "no_access" -> Res.string.login_error_no_access
                            else -> Res.string.login_error_generic
                        }
                    InlineMessage(stringResource(message), MessageKind.Error, Modifier.fillMaxWidth())
                }
                if (state.options.planningCenter) {
                    Button(onClick = onPlanningCenter, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(Res.string.login_planning_center))
                    }
                }
                state.options.developmentLogin?.let { dev ->
                    Column(verticalArrangement = Arrangement.spacedBy(Space.XS)) {
                        OutlinedButton(onClick = onDeveloper, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(Res.string.login_developer, dev.username))
                        }
                        Text(
                            stringResource(Res.string.login_developer_hint),
                            style = PmsTheme.type.caption,
                            color = PmsTheme.colors.contentSubtle,
                        )
                    }
                }
                if (!state.options.planningCenter && state.options.developmentLogin == null) {
                    InlineMessage(stringResource(Res.string.login_unavailable), MessageKind.Info, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
