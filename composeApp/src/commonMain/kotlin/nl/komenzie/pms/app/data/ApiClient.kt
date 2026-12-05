package nl.komenzie.pms.app.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.auth.AuthOptionsDto
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.shared.user.MeDto

class ApiException(
    val status: HttpStatusCode,
) : Exception("PMS API answered $status")

/**
 * Typed access to the PMS REST API. The session lives in an HttpOnly cookie that the browser sends
 * by itself; the app never sees the token.
 */
class ApiClient(
    private val serverUrl: String,
) {
    val http =
        HttpClient {
            expectSuccess = false
            install(ContentNegotiation) { json(PmsJson) }
            install(WebSockets)
        }

    /** WebSocket URL for live updates (ws:// or wss:// matching the server URL). */
    val liveSocketUrl: String = serverUrl.replaceFirst("http", "ws") + ApiPaths.LIVE_SOCKET

    fun url(path: String) = serverUrl + ApiPaths.BASE + path

    suspend fun authOptions(): AuthOptionsDto = http.get(url(ApiPaths.AUTH_OPTIONS)).ok().body()

    /** The logged-in user, or null without a valid session. */
    suspend fun me(): MeDto? {
        val response = http.get(url(ApiPaths.ME))
        return if (response.status == HttpStatusCode.Unauthorized) null else response.ok().body()
    }

    suspend fun devLogin(): MeDto = http.post(url(ApiPaths.AUTH_DEV_LOGIN)).ok().body()

    suspend fun logout() {
        http.post(url(ApiPaths.AUTH_LOGOUT)).ok()
    }

    suspend fun spaces(): List<SpaceDto> = http.get(url(ApiPaths.SPACES)).ok().body()

    private fun HttpResponse.ok(): HttpResponse = if (status.isSuccess()) this else throw ApiException(status)
}
