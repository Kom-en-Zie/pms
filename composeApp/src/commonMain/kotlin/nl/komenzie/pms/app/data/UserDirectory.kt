package nl.komenzie.pms.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.unknown_user
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.user.UserDto
import org.jetbrains.compose.resources.getString
import kotlin.uuid.Uuid

/** Names and avatars of users, for assignees, comments and history. */
class UserDirectory(
    private val graph: AppGraph,
) {
    private val _users = MutableStateFlow<Map<Uuid, UserDto>>(emptyMap())
    val users: StateFlow<Map<Uuid, UserDto>> = _users

    private var unknown = "?"

    init {
        refresh()
        graph.scope.launch {
            unknown = getString(Res.string.unknown_user)
            graph.changes(EntityType.USER).collect { refresh() }
        }
    }

    fun refresh() {
        graph.scope.launch {
            runCatching { graph.api.get<List<UserDto>>(ApiPaths.USERS) }.onSuccess { list -> _users.value = list.associateBy { it.id } }
        }
    }

    fun name(id: Uuid?): String = id?.let { _users.value[it]?.displayName } ?: unknown
}
