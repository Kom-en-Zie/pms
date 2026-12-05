package nl.komenzie.pms.auth

import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import nl.komenzie.pms.common.security.AuthConfig
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Minimal Planning Center API client that calls the API as the logged-in person (their OAuth access
 * token, scopes `people services groups`).
 *
 * NOTE: the endpoint paths follow the public Planning Center API docs but have not been tested
 * against a real organisation yet (the OAuth application doesn't exist yet). Every call is
 * best-effort: a failing call only skips that kind of membership.
 */
@ApplicationScoped
class PlanningCenterApi(
    private val config: AuthConfig,
) {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

    fun get(
        path: String,
        accessToken: String,
    ): JsonObject {
        val request =
            HttpRequest
                .newBuilder(URI.create(config.planningCenter().apiUrl().trimEnd('/') + path))
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        check(response.statusCode() == 200) { "Planning Center returned ${response.statusCode()} for $path" }
        return PmsJson.parseToJsonElement(response.body()).jsonObject
    }

    /** Follows `links.next` (at most [maxPages] pages). */
    fun getAll(
        path: String,
        accessToken: String,
        maxPages: Int = 20,
    ): JsonApiCollection {
        val data = ArrayList<JsonApiResource>()
        val included = ArrayList<JsonApiResource>()
        var next: String? = path
        var pages = 0
        while (next != null && pages++ < maxPages) {
            val page = get(next, accessToken)
            data += JsonApi.resources(page["data"])
            included += JsonApi.resources(page["included"])
            next =
                ((page["links"] as? JsonObject)?.get("next") as? JsonPrimitive)?.contentOrNull?.let { url ->
                    URI.create(url).let { it.rawPath + (it.rawQuery?.let { q -> "?$q" } ?: "") }
                }
        }
        return JsonApiCollection(data, included)
    }
}

/** A Planning Center group a person belongs to, ready to be mirrored as a `directory_group`. */
data class ExternalGroup(
    val kind: DirectoryGroupKind,
    val externalId: String,
    val name: String,
    val parent: ExternalGroup? = null,
)

/** The Planning Center person behind a login. */
data class PlanningCenterPerson(
    val id: String,
    val name: String?,
    val avatarUrl: String?,
    val isOrganizationAdmin: Boolean,
    val peoplePermissions: String?,
)
