package nl.komenzie.pms.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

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
