package nl.komenzie.pms.app.data

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.navigation.Navigator
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.error_forbidden
import nl.komenzie.pms.app.resources.error_generic
import nl.komenzie.pms.app.resources.error_in_use
import nl.komenzie.pms.app.resources.error_invalid
import nl.komenzie.pms.app.resources.error_network
import nl.komenzie.pms.app.resources.error_not_found
import nl.komenzie.pms.app.resources.error_stale
import nl.komenzie.pms.app.resources.error_too_large
import nl.komenzie.pms.app.resources.unknown_user
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.ChangeEventDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.user.MeDto
import nl.komenzie.pms.shared.user.UserDto
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

/** Everything screens share while someone is logged in. */
class AppGraph(
    val api: ApiClient,
    val platform: Platform,
    val me: MeDto,
    val scope: CoroutineScope,
) {
    val cache = ResponseCache()
    val messages = Messages()
    val live = LiveUpdates(api).also { it.start(scope) }
    val users = UserDirectory(this)
    val navigator = Navigator(platform.history)

    private val _unread = MutableStateFlow(0)

    /** Unread notifications, for the badge in the navigation. */
    val unread: StateFlow<Int> = _unread

    init {
        refreshUnread()
        scope.launch { changes(EntityType.NOTIFICATION).collect { refreshUnread() } }
    }

    fun refreshUnread() {
        scope.launch {
            runCatching { api.get<List<NotificationDto>>("${ApiPaths.MY_NOTIFICATIONS}?unreadOnly=true&limit=100") }.onSuccess {
                _unread.value =
                    it.size
            }
        }
    }

    /** Live changes of the given kinds, plus a tick after a resync (then everything may be stale). */
    @OptIn(FlowPreview::class)
    fun changes(
        vararg types: EntityType,
        filter: (ChangeEventDto) -> Boolean = { true },
    ) = merge(
        live.changes.filter { it.entityType in types && filter(it) }.map { },
        live.resyncRequired,
    ).debounce(150.milliseconds)

    /** Runs [block], showing a readable message if it fails. Returns whether it succeeded. */
    suspend fun attempt(block: suspend () -> Unit): Boolean =
        try {
            block()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            messages.error(e)
            false
        }

    fun launchAttempt(block: suspend () -> Unit) {
        scope.launch { attempt(block) }
    }
}

val LocalGraph = staticCompositionLocalOf<AppGraph> { error("No AppGraph: not logged in") }

/** Last loaded responses, so revisiting a screen shows data at once while it refreshes. */
class ResponseCache {
    private val values = HashMap<String, Any?>()

    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: String): T? = values[key] as T?

    fun put(
        key: String,
        value: Any?,
    ) {
        values[key] = value
    }
}

sealed interface Load<out T> {
    data object Loading : Load<Nothing>

    data class Ready<T>(
        val value: T,
    ) : Load<T>

    data class Failed(
        val error: Throwable,
    ) : Load<Nothing>
}

val <T> Load<T>.valueOrNull: T? get() = (this as? Load.Ready<T>)?.value

/**
 * One piece of server data on screen. Starts with the cached value (if any) and refreshes;
 * [update] changes it optimistically before the server confirms.
 */
class Resource<T>(
    private val graph: AppGraph,
    private val scope: CoroutineScope,
    private val key: String,
    private val fetch: suspend () -> T,
) {
    val state = MutableStateFlow<Load<T>>(graph.cache.get<T>(key)?.let { Load.Ready(it) } ?: Load.Loading)

    val value: T? get() = state.value.valueOrNull

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            try {
                set(fetch())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (state.value is Load.Ready) graph.messages.error(e) else state.value = Load.Failed(e)
            }
        }
    }

    fun set(value: T) {
        graph.cache.put(key, value)
        state.value = Load.Ready(value)
    }

    fun update(transform: (T) -> T) {
        value?.let { set(transform(it)) }
    }
}

/** Snackbar messages, shown by the app shell. */
class Messages {
    data class Message(
        val text: String,
        val actionLabel: String? = null,
        val action: (() -> Unit)? = null,
    )

    private val _flow = MutableSharedFlow<Message>(extraBufferCapacity = 8)
    val flow: SharedFlow<Message> = _flow

    fun show(
        text: String,
        actionLabel: String? = null,
        action: (() -> Unit)? = null,
    ) {
        _flow.tryEmit(Message(text, actionLabel, action))
    }

    suspend fun error(e: Throwable) = show(describe(e))

    suspend fun describe(e: Throwable): String =
        when (e) {
            is ApiException -> {
                getString(
                    when {
                        e.problem?.code == "conflict.stale" -> Res.string.error_stale
                        e.problem?.code == "conflict.in_use" || e.problem?.code?.endsWith("in_use") == true -> Res.string.error_in_use
                        e.status == io.ktor.http.HttpStatusCode.Forbidden -> Res.string.error_forbidden
                        e.status == io.ktor.http.HttpStatusCode.NotFound -> Res.string.error_not_found
                        e.status == io.ktor.http.HttpStatusCode.PayloadTooLarge -> Res.string.error_too_large
                        e.status == io.ktor.http.HttpStatusCode.BadRequest -> Res.string.error_invalid
                        else -> Res.string.error_generic
                    },
                )
            }

            else -> {
                getString(Res.string.error_network)
            }
        }
}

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
