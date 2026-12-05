package nl.komenzie.pms.space

import io.quarkus.test.junit.QuarkusTest
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.id
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.unique
import nl.komenzie.pms.url
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test

/** Permissions through the API, as a regular (non-admin) user. */
@QuarkusTest
class AccessApiTest {
    private val admin by lazy { devLogin() }

    @Test
    fun `without a grant a space does not exist for you`() {
        val space = newSpace(admin)
        val user = regularUser()

        api(user.token).get(url(ApiPaths.space(space))).then().statusCode(404)
        api(user.token)
            .get(url(ApiPaths.SPACES))
            .then()
            .statusCode(200)
            .body("id", not(hasItem(space.toString())))
    }

    @Test
    fun `levels are inherited and checked per action`() {
        val media = newSpace(admin)
        val streaming = newSpace(admin, parent = media)
        val user = regularUser()
        grant(admin, media, """{"type":"USER","userId":"${user.id}"}""", "VIEW")

        api(user.token)
            .get(url(ApiPaths.space(streaming)))
            .then()
            .statusCode(200)
            .body("myPermission", equalTo("VIEW"))
        // VIEW may not create lists or manage access.
        api(user.token)
            .body("""{"kind":"SECTION","name":"Nee"}""")
            .post(url(ApiPaths.spaceLists(streaming)))
            .then()
            .statusCode(403)
        api(user.token).get(url(ApiPaths.spaceGrants(streaming))).then().statusCode(403)

        // A higher level on the sub-space applies there only.
        grant(admin, streaming, """{"type":"USER","userId":"${user.id}"}""", "EDIT")
        newList(user.token, streaming)
        api(user.token)
            .body("""{"kind":"SECTION","name":"Nee"}""")
            .post(url(ApiPaths.spaceLists(media)))
            .then()
            .statusCode(403)
    }

    @Test
    fun `access through a custom group`() {
        val space = newSpace(admin)
        val user = regularUser()
        val group = api(admin).body("""{"name":"${unique("Techniek")}"}""").post(url(ApiPaths.DIRECTORY_GROUPS)).id()
        api(admin).put(url(ApiPaths.directoryGroupMember(group, user.id))).then().statusCode(204)
        grant(admin, space, """{"type":"GROUP","groupId":"$group"}""", "MANAGE")

        api(user.token)
            .get(url(ApiPaths.spaceGrants(space)))
            .then()
            .statusCode(200)
            .body("grants", hasSize<Any>(1))
        api(admin)
            .get(url(ApiPaths.directoryGroupMembers(group)))
            .then()
            .statusCode(200)
            .body("id", hasItem(user.id.toString()))

        // Only administrators manage groups.
        api(user.token)
            .body("""{"name":"Mijn groep"}""")
            .post(url(ApiPaths.DIRECTORY_GROUPS))
            .then()
            .statusCode(403)
    }

    @Test
    fun `granting twice changes the level, and grants can be removed`() {
        val space = newSpace(admin)
        val user = regularUser()
        val principal = """{"type":"USER","userId":"${user.id}"}"""
        grant(admin, space, principal, "VIEW")
        val grantId =
            api(admin)
                .body("""{"principal":$principal,"level":"COMMENT"}""")
                .post(url(ApiPaths.spaceGrants(space)))
                .then()
                .statusCode(201)
                .body("level", equalTo("COMMENT"))
                .extract()
                .path<String>("id")
        api(admin).get(url(ApiPaths.spaceGrants(space))).then().body("grants", hasSize<Any>(1))

        api(admin).delete(url(ApiPaths.spaceGrant(space, kotlin.uuid.Uuid.parse(grantId)))).then().statusCode(204)
        api(user.token).get(url(ApiPaths.space(space))).then().statusCode(404)
    }

    @Test
    fun `workflows of the global space are readable from any space you can see`() {
        val space = newSpace(admin)
        val user = regularUser()
        grant(admin, space, """{"type":"USER","userId":"${user.id}"}""", "VIEW")

        api(user.token)
            .get(url(ApiPaths.workflow(WellKnownIds.DEFAULT_WORKFLOW)))
            .then()
            .statusCode(200)
            .body("name", equalTo("Standaard"))
        api(
            user.token,
        ).get(url(ApiPaths.spaceWorkflows(space))).then().statusCode(200).body("id", hasItem(WellKnownIds.DEFAULT_WORKFLOW.toString()))
        // But not changeable.
        api(user.token)
            .body("""{"name":"Anders"}""")
            .patch(url(ApiPaths.workflow(WellKnownIds.DEFAULT_WORKFLOW)))
            .then()
            .statusCode(404)
    }

    @Test
    fun `settings are inherited and overridden below`() {
        val parent = newSpace(admin)
        val child = newSpace(admin, parent = parent)
        api(admin)
            .body("\"SUNDAY\"")
            .put(url(ApiPaths.spaceSetting(parent, "general.week_starts_on")))
            .then()
            .statusCode(200)

        api(admin)
            .get(url(ApiPaths.spaceSettings(child)))
            .then()
            .statusCode(200)
            .body("effective.find { it.key == 'general.week_starts_on' }.value", equalTo("SUNDAY"))
            .body("effective.find { it.key == 'general.week_starts_on' }.sourceSpaceId", equalTo(parent.toString()))

        api(admin)
            .body("\"FRIDAY\"")
            .put(url(ApiPaths.spaceSetting(child, "general.week_starts_on")))
            .then()
            .statusCode(200)
        api(admin)
            .get(url(ApiPaths.spaceSettings(child)))
            .then()
            .body("effective.find { it.key == 'general.week_starts_on' }.value", equalTo("FRIDAY"))

        // Unknown keys, invalid values and org-wide settings on a normal space are refused.
        api(admin)
            .body("1")
            .put(url(ApiPaths.spaceSetting(child, "nope")))
            .then()
            .statusCode(400)
        api(admin)
            .body("\"SOMEDAY\"")
            .put(url(ApiPaths.spaceSetting(child, "general.week_starts_on")))
            .then()
            .statusCode(400)
        api(admin)
            .body("\"UTC\"")
            .put(url(ApiPaths.spaceSetting(child, "general.time_zone")))
            .then()
            .statusCode(400)
    }

    @Test
    fun `spaces can be renamed, moved, archived and deleted when empty`() {
        val a = newSpace(admin)
        val b = newSpace(admin)
        val child = newSpace(admin, parent = a)

        api(
            admin,
        ).body(
            """{"name":"${unique("Hernoemd")}","color":{"value":"#112233"}}""",
        ).patch(url(ApiPaths.space(child)))
            .then()
            .statusCode(200)
            .body("color", equalTo("#112233"))
        api(
            admin,
        ).body("""{"parentId":"$b"}""").post(url(ApiPaths.spaceMove(child))).then().statusCode(200).body("parentId", equalTo(b.toString()))
        api(admin)
            .body("""{"parentId":"$child"}""")
            .post(url(ApiPaths.spaceMove(b)))
            .then()
            .statusCode(400)

        api(admin)
            .delete(url(ApiPaths.space(b)))
            .then()
            .statusCode(409)
            .body("code", equalTo("space.not_empty"))
        api(admin)
            .body("""{"archived":true}""")
            .patch(url(ApiPaths.space(b)))
            .then()
            .statusCode(200)
            .body("archivedAt", not(equalTo(null)))
        api(admin).delete(url(ApiPaths.space(child))).then().statusCode(204)
        api(admin).get(url(ApiPaths.space(child))).then().statusCode(404)
    }

    @Test
    fun `stale updates are refused`() {
        val space = newSpace(admin)
        api(admin)
            .body("""{"description":"Eerste","expectedVersion":0}""")
            .patch(url(ApiPaths.space(space)))
            .then()
            .statusCode(200)
        api(admin)
            .body("""{"description":"Tweede","expectedVersion":0}""")
            .patch(url(ApiPaths.space(space)))
            .then()
            .statusCode(409)
            .body("code", equalTo("conflict.stale"))
    }
}
