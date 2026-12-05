package nl.komenzie.pms.auth

import jakarta.enterprise.context.ApplicationScoped
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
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

/** A JSON:API resource object (`{"type", "id", "attributes", "relationships"}`). */
data class JsonApiResource(
    val type: String,
    val id: String,
    val attributes: JsonObject,
    val relationships: JsonObject,
) {
    fun string(name: String): String? = (attributes[name] as? JsonPrimitive)?.contentOrNull

    fun boolean(name: String): Boolean? = (attributes[name] as? JsonPrimitive)?.booleanOrNull

    /** The id of a to-one relationship. */
    fun relatedId(name: String): String? =
        ((relationships[name] as? JsonObject)?.get("data") as? JsonObject)?.get("id")?.let { (it as? JsonPrimitive)?.contentOrNull }
}

/** All pages of a JSON:API collection, plus everything that was `include`d. */
data class JsonApiCollection(
    val data: List<JsonApiResource>,
    val included: List<JsonApiResource>,
) {
    fun includedById(type: String): Map<String, JsonApiResource> = included.filter { it.type == type }.associateBy { it.id }
}

object JsonApi {
    fun resources(element: JsonElement?): List<JsonApiResource> =
        when (element) {
            is JsonArray -> element.map { resource(it.jsonObject) }
            is JsonObject -> listOf(resource(element))
            else -> emptyList()
        }

    fun resource(obj: JsonObject) =
        JsonApiResource(
            type = (obj["type"] as JsonPrimitive).content,
            id = (obj["id"] as JsonPrimitive).content,
            attributes = obj["attributes"] as? JsonObject ?: JsonObject(emptyMap()),
            relationships = obj["relationships"] as? JsonObject ?: JsonObject(emptyMap()),
        )
}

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

/**
 * Turns Planning Center API responses into groups. Pure functions, so they can be tested with
 * recorded (fictional) responses.
 */
object PlanningCenterDirectoryMapper {
    fun person(me: JsonObject): PlanningCenterPerson {
        val resource = JsonApi.resource(me["data"]!!.jsonObject)
        return PlanningCenterPerson(
            id = resource.id,
            name = resource.string("name"),
            avatarUrl = resource.string("avatar"),
            isOrganizationAdmin = resource.boolean("site_administrator") ?: false,
            peoplePermissions = resource.string("people_permissions"),
        )
    }

    /** The person's permission level in Services, from `/services/v2/me`. */
    fun servicesPermissions(me: JsonObject): String? = JsonApi.resource(me["data"]!!.jsonObject).string("permissions")

    /** App permissions as groups with external id `<app>:<permission>`. */
    fun appPermissions(
        person: PlanningCenterPerson,
        servicesPermissions: String?,
    ): List<ExternalGroup> =
        buildList {
            if (person.isOrganizationAdmin) add(permission("organization", "Administrator"))
            person.peoplePermissions?.takeIf { it.isNotBlank() }?.let { add(permission("people", it)) }
            servicesPermissions?.takeIf { it.isNotBlank() }?.let { add(permission("services", it)) }
        }

    private fun permission(
        app: String,
        level: String,
    ) = ExternalGroup(DirectoryGroupKind.APP_PERMISSION, "$app:$level", "${app.replaceFirstChar { it.uppercase() }}: $level")

    /** Teams and team positions from `person_team_position_assignments?include=team_position`. */
    fun teamPositions(
        assignments: JsonApiCollection,
        teamNames: Map<String, String>,
    ): List<ExternalGroup> {
        val positions = assignments.includedById("TeamPosition")
        return assignments.data
            .mapNotNull { assignment -> assignment.relatedId("team_position")?.let(positions::get) }
            .flatMap { position ->
                val teamId = position.relatedId("team") ?: return@flatMap emptyList()
                val team = team(teamId, teamNames)
                listOf(
                    team,
                    ExternalGroup(DirectoryGroupKind.SERVICES_TEAM_POSITION, position.id, position.string("name") ?: position.id, team),
                )
            }.distinct()
    }

    /** Teams the person leads, from `team_leaders?include=team`. */
    fun teamLeaders(
        leaders: JsonApiCollection,
        teamNames: Map<String, String>,
    ): List<ExternalGroup> =
        leaders.data
            .mapNotNull { it.relatedId("team") }
            .distinct()
            .map { teamId ->
                val team = team(teamId, teamNames)
                ExternalGroup(DirectoryGroupKind.SERVICES_TEAM_LEADERS, teamId, "${team.name}: leiders", team)
            }

    /** Groups from `memberships?include=group`. */
    fun groups(memberships: JsonApiCollection): List<ExternalGroup> {
        val groups = memberships.includedById("Group")
        return memberships.data
            .mapNotNull { it.relatedId("group") }
            .distinct()
            .map { id -> ExternalGroup(DirectoryGroupKind.GROUPS_GROUP, id, groups[id]?.string("name") ?: "Groep $id") }
    }

    fun teamNames(teams: JsonApiCollection): Map<String, String> = teams.data.associate { it.id to (it.string("name") ?: "Team ${it.id}") }

    private fun team(
        id: String,
        names: Map<String, String>,
    ) = ExternalGroup(DirectoryGroupKind.SERVICES_TEAM, id, names[id] ?: "Team $id")
}
