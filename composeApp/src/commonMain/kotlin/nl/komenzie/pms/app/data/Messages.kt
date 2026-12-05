package nl.komenzie.pms.app.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.error_forbidden
import nl.komenzie.pms.app.resources.error_generic
import nl.komenzie.pms.app.resources.error_in_use
import nl.komenzie.pms.app.resources.error_invalid
import nl.komenzie.pms.app.resources.error_network
import nl.komenzie.pms.app.resources.error_not_found
import nl.komenzie.pms.app.resources.error_stale
import nl.komenzie.pms.app.resources.error_too_large
import org.jetbrains.compose.resources.getString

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
