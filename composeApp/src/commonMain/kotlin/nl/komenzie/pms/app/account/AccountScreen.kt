package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.komenzie.pms.app.components.LiveIndicator
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.button.OutlinedButton
import nl.komenzie.pms.app.designsystem.foundation.Icon
import nl.komenzie.pms.app.designsystem.foundation.Text
import nl.komenzie.pms.app.designsystem.icons.PmsIcons
import nl.komenzie.pms.app.designsystem.layout.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.layout.Scaffold
import nl.komenzie.pms.app.designsystem.layout.SectionHeader
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_appearance
import nl.komenzie.pms.app.resources.account_devices
import nl.komenzie.pms.app.resources.account_notifications
import nl.komenzie.pms.app.resources.account_users
import nl.komenzie.pms.app.resources.action_logout
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.shell.rememberModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun AccountScreen(onLogout: () -> Unit) {
    val graph = LocalGraph.current
    val model = rememberModel { AccountModel(graph, it) }
    val settings by model.settings.state.collectAsState()
    val sessions by model.sessions.state.collectAsState()
    val accounts =
        model.accounts
            ?.state
            ?.collectAsState()
            ?.value
    val me = graph.me

    Scaffold(topBar = { PmsCenteredTopBar(stringResource(Res.string.nav_account), actions = { LiveIndicator() }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item(key = "profile") { ProfileHeader(me) }
            item(key = "appearance") {
                SectionHeader(stringResource(Res.string.account_appearance))
                ThemePreference(graph.appearance.theme, graph.appearance::choose)
            }
            item(key = "notifications") {
                SectionHeader(stringResource(Res.string.account_notifications))
                val loaded = settings.valueOrNull != null
                NotificationPreferences(muted = if (loaded) model.muted else emptySet(), enabled = loaded, onChange = model::setMuted)
            }
            item(key = "devices") { SectionHeader(stringResource(Res.string.account_devices)) }
            items(sessions.valueOrNull.orEmpty(), key = { it.id.toString() }) { session ->
                SessionRow(session, onRevoke = { model.revoke(session) }, modifier = Modifier.animateItem())
            }
            item(key = "logout") {
                Box(Modifier.padding(vertical = 16.dp)) {
                    OutlinedButton(onClick = onLogout) {
                        Icon(PmsIcons.Logout, null, Modifier.size(20.dp))
                        Text(stringResource(Res.string.action_logout))
                    }
                }
            }
            if (accounts != null) {
                item(key = "users") { SectionHeader(stringResource(Res.string.account_users)) }
                items(accounts.valueOrNull.orEmpty(), key = { "u-${it.user.id}" }) { account ->
                    UserRow(
                        account,
                        isSelf = account.user.id == me.user.id,
                        onChange = { model.updateUser(account, it) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}
