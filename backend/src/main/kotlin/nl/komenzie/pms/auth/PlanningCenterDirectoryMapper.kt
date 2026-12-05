package nl.komenzie.pms.auth

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import nl.komenzie.pms.shared.directory.DirectoryGroupKind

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
