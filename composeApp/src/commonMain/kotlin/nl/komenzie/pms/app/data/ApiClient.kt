package nl.komenzie.pms.app.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import nl.komenzie.pms.app.platform.PickedFile
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.ProblemDetails
import nl.komenzie.pms.shared.attachment.AttachmentDto
import nl.komenzie.pms.shared.auth.AuthOptionsDto
import nl.komenzie.pms.shared.user.MeDto
import kotlin.uuid.Uuid

/** A non-success answer from the API, with its RFC 9457 problem details when it sent them. */
class ApiException(
    val status: HttpStatusCode,
    val problem: ProblemDetails?,
) : Exception("PMS API answered $status${problem?.code?.let { " ($it)" } ?: ""}")

/**
 * Typed access to the PMS REST API. Paths come from `ApiPaths` in :shared. The session lives in an
 * HttpOnly cookie that the browser sends by itself; the app never sees the token.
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

    /** Where the browser can open or download an attachment. */
    fun contentUrl(attachmentId: Uuid) = url(ApiPaths.attachmentContent(attachmentId))

    suspend inline fun <reified R> get(path: String): R = http.get(url(path)).checked().body()

    suspend inline fun <reified B, reified R> post(
        path: String,
        body: B,
    ): R = http.post(url(path)) { json(body) }.checked().body()

    suspend inline fun <reified B, reified R> put(
        path: String,
        body: B,
    ): R = http.put(url(path)) { json(body) }.checked().body()

    suspend inline fun <reified B, reified R> patch(
        path: String,
        body: B,
    ): R = http.patch(url(path)) { json(body) }.checked().body()

    /** A call without a request body whose response body we don't need. */
    suspend fun call(
        method: String,
        path: String,
    ) {
        when (method) {
            "POST" -> http.post(url(path))
            "PUT" -> http.put(url(path))
            "DELETE" -> http.delete(url(path))
            else -> error("Unsupported method $method")
        }.checked()
    }

    /** A PUT without a body that answers with a DTO (e.g. assigning someone). */
    suspend inline fun <reified R> putEmpty(path: String): R = http.put(url(path)).checked().body()

    suspend inline fun <reified R> deleteWithResult(path: String): R = http.delete(url(path)).checked().body()

    suspend fun upload(
        path: String,
        file: PickedFile,
    ): AttachmentDto =
        http
            .submitFormWithBinaryData(
                url(path),
                formData {
                    append(
                        "file",
                        file.bytes,
                        Headers.build {
                            append(HttpHeaders.ContentType, file.contentType)
                            append(HttpHeaders.ContentDisposition, "filename=\"${file.name.replace("\"", "")}\"")
                        },
                    )
                },
            ).checked()
            .body()

    suspend fun bytes(path: String): ByteArray = http.get(url(path)).checked().bodyAsBytes()

    suspend fun authOptions(): AuthOptionsDto = get(ApiPaths.AUTH_OPTIONS)

    /** The logged-in user, or null without a valid session. */
    suspend fun me(): MeDto? {
        val response = http.get(url(ApiPaths.ME))
        return if (response.status == HttpStatusCode.Unauthorized) null else response.checked().body()
    }

    suspend fun devLogin(): MeDto = http.post(url(ApiPaths.AUTH_DEV_LOGIN)).checked().body()

    suspend fun logout() = call("POST", ApiPaths.AUTH_LOGOUT)

    @PublishedApi
    internal inline fun <reified B> HttpRequestBuilder.json(body: B) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    @PublishedApi
    internal suspend fun HttpResponse.checked(): HttpResponse {
        if (status.isSuccess()) return this
        val problem = runCatching { PmsJson.decodeFromString(ProblemDetails.serializer(), bodyAsText()) }.getOrNull()
        throw ApiException(status, problem)
    }
}
