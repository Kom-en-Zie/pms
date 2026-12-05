package nl.komenzie.pms.app.account

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Resource
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationSettings
import nl.komenzie.pms.shared.user.SessionDto
import nl.komenzie.pms.shared.user.UpdateUserRequest
import nl.komenzie.pms.shared.user.UserAccountDto

internal class AccountModel(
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
