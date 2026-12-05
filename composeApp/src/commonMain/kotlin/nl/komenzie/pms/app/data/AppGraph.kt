package nl.komenzie.pms.app.data

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.navigation.Navigator
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.live.ChangeEventDto
import nl.komenzie.pms.shared.live.EntityType
import nl.komenzie.pms.shared.notification.NotificationDto
import nl.komenzie.pms.shared.user.MeDto
import kotlin.time.Duration.Companion.milliseconds

/** Everything screens share while someone is logged in. */
class AppGraph(
    val api: ApiClient,
    val platform: Platform,
    val appearance: Appearance,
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
