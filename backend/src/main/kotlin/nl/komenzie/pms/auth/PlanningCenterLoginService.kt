package nl.komenzie.pms.auth

import jakarta.enterprise.context.ApplicationScoped
import nl.komenzie.pms.common.persistence.toJava
import nl.komenzie.pms.common.security.AuthConfig
import nl.komenzie.pms.common.security.SessionService
import nl.komenzie.pms.directory.DirectorySyncService
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.settings.LoginPolicy
import nl.komenzie.pms.shared.settings.SpaceSettings
import nl.komenzie.pms.space.AccessService
import nl.komenzie.pms.space.SpaceSettingEntity
import nl.komenzie.pms.space.SpaceSettingId
import nl.komenzie.pms.user.LoginIdentity
import nl.komenzie.pms.user.UserService
import org.eclipse.microprofile.jwt.JsonWebToken
import org.jboss.logging.Logger

sealed interface LoginResult {
    data class Success(
        val cookie: jakarta.ws.rs.core.NewCookie,
    ) : LoginResult

    data class Denied(
        val code: String,
    ) : LoginResult
}

@ApplicationScoped
class PlanningCenterLoginService(
    private val config: AuthConfig,
    private val api: PlanningCenterApi,
    private val users: UserService,
    private val directory: DirectorySyncService,
    private val access: AccessService,
    private val sessions: SessionService,
) {
    private val log = Logger.getLogger(PlanningCenterLoginService::class.java)

    fun complete(
        idToken: JsonWebToken,
        accessToken: String,
        userAgent: String?,
    ): LoginResult {
        // Anyone with any Planning Center account can authorise the app; only our church may log in.
        val expectedOrganization = config.planningCenter().organizationId().orElse(null)
        val organization = idToken.getClaim<Any>("organization_id")?.toString()
        if (expectedOrganization == null) {
            log.error("pms.auth.planning-center.organization-id is not set; refusing every Planning Center login")
            return LoginResult.Denied("not_configured")
        }
        if (organization != expectedOrganization) {
            log.infof("Refused Planning Center login from organisation %s", organization)
            return LoginResult.Denied("wrong_organization")
        }

        val person = runCatching { PlanningCenterDirectoryMapper.person(api.get("/people/v2/me", accessToken)) }
        person.exceptionOrNull()?.let { log.warn("Could not load the Planning Center person", it) }
        val personId = person.getOrNull()?.id
        val user =
            users.login(
                LoginIdentity(
                    provider = AuthProvider.PLANNING_CENTER,
                    issuer = idToken.issuer,
                    subject = idToken.subject,
                    externalId = personId,
                    displayName = idToken.getClaim<String>("name") ?: person.getOrNull()?.name ?: "Onbekend",
                    email = idToken.getClaim<String>("email"),
                    avatarUrl = person.getOrNull()?.avatarUrl,
                    grantAdmin = personId != null && personId in config.planningCenter().adminPersonIds().orElse(emptyList()),
                ),
            )
        person.getOrNull()?.let { directory.syncMemberships(user.id, fetchMemberships(it, accessToken)) }

        if (!user.isAdmin && loginPolicy() == LoginPolicy.GRANTED_USERS_ONLY && access.levels(access.subjectOf(user.id, false)).isEmpty()) {
            return LoginResult.Denied("no_access")
        }
        val session = sessions.create(user.id, AuthProvider.PLANNING_CENTER, userAgent)
        return LoginResult.Success(sessions.cookie(session.token))
    }

    private fun fetchMemberships(
        person: PlanningCenterPerson,
        token: String,
    ): Map<DirectoryGroupKind, List<ExternalGroup>> {
        val result = LinkedHashMap<DirectoryGroupKind, List<ExternalGroup>>()
        val mapper = PlanningCenterDirectoryMapper

        fun attempt(
            what: String,
            block: () -> Unit,
        ) = runCatching(block).onFailure { log.warnf(it, "Could not load %s from Planning Center; keeping the previous data", what) }

        val teamNames = runCatching { mapper.teamNames(api.getAll("/services/v2/teams?per_page=100", token)) }.getOrDefault(emptyMap())
        attempt("team positions") {
            val path = "/services/v2/people/${person.id}/person_team_position_assignments?include=team_position&per_page=100"
            val groups = mapper.teamPositions(api.getAll(path, token), teamNames)
            result[DirectoryGroupKind.SERVICES_TEAM] = groups.filter { it.kind == DirectoryGroupKind.SERVICES_TEAM }
            result[DirectoryGroupKind.SERVICES_TEAM_POSITION] = groups.filter { it.kind == DirectoryGroupKind.SERVICES_TEAM_POSITION }
        }
        attempt("team leaders") {
            result[DirectoryGroupKind.SERVICES_TEAM_LEADERS] =
                mapper.teamLeaders(api.getAll("/services/v2/people/${person.id}/team_leaders?include=team&per_page=100", token), teamNames)
        }
        attempt("groups") {
            result[DirectoryGroupKind.GROUPS_GROUP] =
                mapper.groups(api.getAll("/groups/v2/people/${person.id}/memberships?include=group&per_page=100", token))
        }
        attempt("app permissions") {
            val servicesPermissions = runCatching { api.get("/services/v2/me", token) }.getOrNull()?.let { mapper.servicesPermissions(it) }
            result[DirectoryGroupKind.APP_PERMISSION] = mapper.appPermissions(person, servicesPermissions)
        }
        return result
    }

    private fun loginPolicy(): LoginPolicy =
        SpaceSettingEntity
            .findById(SpaceSettingId(WellKnownIds.GLOBAL_SPACE.toJava(), SpaceSettings.LOGIN_POLICY.key))
            ?.let { SpaceSettings.LOGIN_POLICY.decode(PmsJson.parseToJsonElement(it.value)) }
            ?: SpaceSettings.LOGIN_POLICY.default
}
