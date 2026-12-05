package nl.komenzie.pms.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.app.data.valueOrNull
import nl.komenzie.pms.app.designsystem.Avatar
import nl.komenzie.pms.app.designsystem.PmsCenteredTopBar
import nl.komenzie.pms.app.designsystem.PmsIcons
import nl.komenzie.pms.app.designsystem.ReadableWidth
import nl.komenzie.pms.app.designsystem.SectionHeader
import nl.komenzie.pms.app.designsystem.formatRelative
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.account_admin
import nl.komenzie.pms.app.resources.account_devices
import nl.komenzie.pms.app.resources.account_last_seen
import nl.komenzie.pms.app.resources.account_notifications
import nl.komenzie.pms.app.resources.account_this_device
import nl.komenzie.pms.app.resources.account_user_active
import nl.komenzie.pms.app.resources.account_user_admin
import nl.komenzie.pms.app.resources.account_users
import nl.komenzie.pms.app.resources.action_logout
import nl.komenzie.pms.app.resources.nav_account
import nl.komenzie.pms.app.resources.notif_pref_comment_added
import nl.komenzie.pms.app.resources.notif_pref_comment_mentioned
import nl.komenzie.pms.app.resources.notif_pref_task_assigned
import nl.komenzie.pms.app.resources.notif_pref_task_stage_changed
import nl.komenzie.pms.app.shell.rememberModel
import nl.komenzie.pms.app.spaces.LiveIndicator
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationSettings
import nl.komenzie.pms.shared.notification.NotificationTypes
import nl.komenzie.pms.shared.user.SessionDto
import nl.komenzie.pms.shared.user.UpdateUserRequest
import nl.komenzie.pms.shared.user.UserAccountDto
import org.jetbrains.compose.resources.stringResource

private class AccountModel(
    val graph: AppGraph,
    scope: CoroutineScope,
) {
    val settings = Resource(graph, scope, "my-settings") { graph.api.get<Map<String, JsonElement>>(ApiPaths.MY_SETTINGS) }
    val sessions = Resource(graph, scope, "my-sessions") { graph.api.get<List<SessionDto>>(ApiPaths.MY_SESSIONS) }
    val accounts =
        if (graph.me.isAdmin) {
            Resource(
                graph,
                scope,
                "accounts",
            ) { graph.api.get<List<UserAccountDto>>(ApiPaths.USERS + "/accounts") }
        } else {
            null
        }

    init {
        accounts?.let { resource -> scope.launch { graph.changes(EntityType.USER).collect { resource.refresh() } } }
    }

    val muted: Set<String>
        get() =
            (settings.value?.get(NotificationSettings.MUTED_TYPES) as? JsonArray)
                ?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNull
                }?.toSet()
                .orEmpty()

    fun setMuted(
        type: String,
        mute: Boolean,
    ) {
        val next = JsonArray((if (mute) muted + type else muted - type).map(::JsonPrimitive))
        settings.update { it + (NotificationSettings.MUTED_TYPES to next) }
        graph.launchAttempt {
            settings.set(graph.api.put<JsonElement, Map<String, JsonElement>>(ApiPaths.mySetting(NotificationSettings.MUTED_TYPES), next))
        }
    }

    fun revoke(session: SessionDto) {
        sessions.update { all -> all.filter { it.id != session.id } }
        graph.launchAttempt { graph.api.call("DELETE", ApiPaths.mySession(session.id)) }
    }

    fun updateUser(
        account: UserAccountDto,
        request: UpdateUserRequest,
    ) = graph.launchAttempt {
        val updated = graph.api.patch<UpdateUserRequest, UserAccountDto>(ApiPaths.user(account.user.id), request)
        accounts?.update { all -> all.map { if (it.user.id == updated.user.id) updated else it } }
    }
}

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
            item(key = "profile") {
                Row(Modifier.padding(vertical = 16.dp).widthIn(max = ReadableWidth), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(me.user.displayName, 56.dp)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(me.user.displayName, style = MaterialTheme.typography.titleLarge)
                        me.email?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (me.isAdmin) AssistChip(onClick = {}, label = { Text(stringResource(Res.string.account_admin)) })
                }
            }
            item(key = "notifications") {
                SectionHeader(stringResource(Res.string.account_notifications))
                val muted = if (settings.valueOrNull != null) model.muted else emptySet()
                Column(Modifier.widthIn(max = ReadableWidth)) {
                    listOf(
                        NotificationTypes.TASK_ASSIGNED to Res.string.notif_pref_task_assigned,
                        NotificationTypes.TASK_STAGE_CHANGED to Res.string.notif_pref_task_stage_changed,
                        NotificationTypes.COMMENT_ADDED to Res.string.notif_pref_comment_added,
                        NotificationTypes.COMMENT_MENTIONED to Res.string.notif_pref_comment_mentioned,
                    ).forEach { (type, label) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(label), modifier = Modifier.weight(1f))
                            Switch(
                                checked = type !in muted,
                                onCheckedChange = { model.setMuted(type, !it) },
                                enabled =
                                    settings.valueOrNull != null,
                            )
                        }
                    }
                }
            }
            item(key = "devices") { SectionHeader(stringResource(Res.string.account_devices)) }
            items(sessions.valueOrNull.orEmpty(), key = { it.id.toString() }) { session ->
                Row(
                    Modifier
                        .widthIn(max = ReadableWidth)
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (session.current) stringResource(Res.string.account_this_device) else browserName(session.userAgent),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            stringResource(Res.string.account_last_seen, formatRelative(session.lastSeenAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!session.current) TextButton(onClick = { model.revoke(session) }) { Text(stringResource(Res.string.action_logout)) }
                }
            }
            item(key = "logout") {
                Box(Modifier.padding(vertical = 16.dp)) {
                    Button(onClick = onLogout, colors = ButtonDefaults.filledTonalButtonColors()) {
                        Icon(PmsIcons.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_logout))
                    }
                }
            }
            if (accounts != null) {
                item(key = "users") { SectionHeader(stringResource(Res.string.account_users)) }
                items(accounts.valueOrNull.orEmpty(), key = { "u-${it.user.id}" }) { account ->
                    val self = account.user.id == me.user.id
                    Row(
                        Modifier
                            .widthIn(max = ReadableWidth)
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .animateItem(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Avatar(account.user.displayName, 32.dp)
                        Column(Modifier.weight(1f)) {
                            Text(account.user.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            account.email?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(Res.string.account_user_admin), style = MaterialTheme.typography.labelSmall)
                            Switch(
                                account.isAdmin,
                                onCheckedChange = { model.updateUser(account, UpdateUserRequest(isAdmin = it)) },
                                enabled = !self,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(Res.string.account_user_active), style = MaterialTheme.typography.labelSmall)
                            Switch(
                                account.user.isActive,
                                onCheckedChange = { model.updateUser(account, UpdateUserRequest(isActive = it)) },
                                enabled = !self,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A readable name for a device from its user agent. */
private fun browserName(userAgent: String?): String {
    val agent = userAgent.orEmpty()
    val browser =
        when {
            "Edg/" in agent -> "Edge"
            "Firefox/" in agent -> "Firefox"
            "Chrome/" in agent -> "Chrome"
            "Safari/" in agent -> "Safari"
            else -> agent.take(40).ifEmpty { "?" }
        }
    val os =
        when {
            "iPhone" in agent || "iPad" in agent -> "iOS"
            "Android" in agent -> "Android"
            "Mac OS" in agent -> "macOS"
            "Windows" in agent -> "Windows"
            "Linux" in agent -> "Linux"
            else -> null
        }
    return listOfNotNull(browser, os).joinToString(" · ")
}
