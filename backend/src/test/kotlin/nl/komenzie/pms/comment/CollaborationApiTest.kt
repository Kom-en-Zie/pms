package nl.komenzie.pms.comment

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.id
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.url
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.startsWith
import org.junit.jupiter.api.Test
import java.util.Base64
import kotlin.uuid.Uuid

/** Comments, attachments, saved views, external links, and the user's own data. */
@QuarkusTest
class CollaborationApiTest {
    private val admin by lazy { devLogin() }

    /** A 1×1 PNG. */
    private val png =
        Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
        )

    private fun upload(
        path: String,
        name: String,
        type: String,
        bytes: ByteArray,
        token: String = admin,
    ): Uuid =
        given()
            .cookie(SESSION_COOKIE, token)
            .multiPart("file", name, bytes, type)
            .post(url(path))
            .id()

    @Test
    fun `files used in a task show up in its attachments section`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val uploaded = upload(ApiPaths.taskAttachments(task), "mixer.png", "image/png", png)
        val quote = upload(ApiPaths.spaceAttachments(space), "offerte.pdf", "application/pdf", "%PDF-1.4 test".toByteArray())

        api(admin)
            .get(url(ApiPaths.attachment(uploaded)))
            .then()
            .body("imageWidth", equalTo(1))
            .body("contentType", equalTo("image/png"))

        api(admin)
            .body("""{"body":"Offerte: link:attachment:$quote[offerte.pdf]"}""")
            .post(url(ApiPaths.taskComments(task)))
            .then()
            .statusCode(201)
        api(admin)
            .get(url(ApiPaths.taskAttachments(task)))
            .then()
            .statusCode(200)
            .body("attachment.id", containsInAnyOrder(uploaded.toString(), quote.toString()))
            .body("find { it.attachment.id == '$quote' }.usages[0].source", equalTo("COMMENT"))
            .body("find { it.attachment.id == '$uploaded' }.usages[0].source", equalTo("UPLOAD"))

        api(admin).delete(url(ApiPaths.taskAttachment(task, uploaded))).then().statusCode(204)
        api(admin).get(url(ApiPaths.taskAttachments(task))).then().body("attachment.id", equalTo(listOf(quote.toString())))
    }

    @Test
    fun `downloads are inline only for safe types`() {
        val space = newSpace(admin)
        val image = upload(ApiPaths.spaceAttachments(space), "foto.png", "image/png", png)
        val page = upload(ApiPaths.spaceAttachments(space), "evil.html", "text/html", "<script>alert(1)</script>".toByteArray())

        given()
            .cookie(SESSION_COOKIE, admin)
            .get(url(ApiPaths.attachmentContent(image)))
            .then()
            .statusCode(200)
            .contentType("image/png")
            .header("Content-Disposition", startsWith("inline"))
            .header("X-Content-Type-Options", "nosniff")
        given()
            .cookie(SESSION_COOKIE, admin)
            .get(url(ApiPaths.attachmentContent(page)))
            .then()
            .statusCode(200)
            .contentType("application/octet-stream")
            .header("Content-Disposition", startsWith("attachment"))
            .header("Content-Security-Policy", containsString("sandbox"))
    }

    @Test
    fun `files are only visible to people who can see their space`() {
        val space = newSpace(admin)
        val file = upload(ApiPaths.spaceAttachments(space), "geheim.txt", "text/plain", "x".toByteArray())
        val outsider = regularUser()

        given()
            .cookie(SESSION_COOKIE, outsider.token)
            .get(url(ApiPaths.attachmentContent(file)))
            .then()
            .statusCode(404)
    }

    @Test
    fun `comments can be edited by their author and deleted`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val commenter = regularUser("Test Reageerder")
        grant(admin, space, """{"type":"USER","userId":"${commenter.id}"}""", "COMMENT")

        val comment = api(commenter.token).body("""{"body":"Eerste opmerking"}""").post(url(ApiPaths.taskComments(task))).id()
        api(commenter.token)
            .body("""{"title":"Nee"}""")
            .patch(url(ApiPaths.task(task)))
            .then()
            .statusCode(403)
        api(admin)
            .body("""{"body":"Niet van mij"}""")
            .patch(url(ApiPaths.comment(comment)))
            .then()
            .statusCode(403)
        api(
            commenter.token,
        ).body(
            """{"body":"Aangepast"}""",
        ).patch(url(ApiPaths.comment(comment)))
            .then()
            .statusCode(200)
            .body("editedAt", org.hamcrest.Matchers.notNullValue())

        // The task creator watches the task and hears about the comment.
        api(admin).get(url(ApiPaths.MY_NOTIFICATIONS)).then().body("type", hasItem("comment.added"))

        api(admin).delete(url(ApiPaths.comment(comment))).then().statusCode(204)
        api(
            admin,
        ).get(
            url(ApiPaths.taskComments(task)),
        ).then()
            .body("[0].body", equalTo(""))
            .body("[0].deletedAt", org.hamcrest.Matchers.notNullValue())
    }

    @Test
    fun `private views are only visible to their owner`() {
        val space = newSpace(admin)
        val list = newList(admin, space)
        val user = regularUser()
        grant(admin, space, """{"type":"USER","userId":"${user.id}"}""", "VIEW")

        api(
            admin,
        ).body("""{"name":"Bord","type":"BOARD","config":{"groupBy":"stage"}}""").post(url(ApiPaths.listViews(list))).then().statusCode(201)
        val mine = api(user.token).body("""{"name":"Mijn taken","type":"LIST","private":true}""").post(url(ApiPaths.listViews(list))).id()
        // VIEW is not enough for a shared view.
        api(user.token)
            .body("""{"name":"Gedeeld","type":"LIST"}""")
            .post(url(ApiPaths.listViews(list)))
            .then()
            .statusCode(403)

        api(user.token).get(url(ApiPaths.listViews(list))).then().body("name", containsInAnyOrder("Bord", "Mijn taken"))
        api(admin).get(url(ApiPaths.listViews(list))).then().body("name", equalTo(listOf("Bord")))
        api(
            user.token,
        ).body("""{"name":"Hernoemd"}""").patch(url(ApiPaths.view(mine))).then().statusCode(200).body("name", equalTo("Hernoemd"))
    }

    @Test
    fun `projects link to things outside PMS`() {
        val project = newList(admin, newSpace(admin), "PROJECT")
        val link =
            api(admin)
                .body("""{"provider":"PLANNING_CENTER","kind":"SERVICES_PLAN","externalId":"12345","title":"Kerstdienst"}""")
                .post(url(ApiPaths.listLinks(project)))
                .id()
        api(
            admin,
        ).body(
            """{"provider":"WEB","kind":"WEBSITE","url":"javascript:alert(1)"}""",
        ).post(url(ApiPaths.listLinks(project)))
            .then()
            .statusCode(400)
        api(admin).get(url(ApiPaths.listLinks(project))).then().body("title", equalTo(listOf("Kerstdienst")))
        api(admin).delete(url(ApiPaths.link(link))).then().statusCode(204)
    }

    @Test
    fun `personal settings, sessions and users`() {
        val user = regularUser("Test Instellingen")

        api(
            user.token,
        ).body(
            """{"theme":"dark"}""",
        ).put(url(ApiPaths.mySetting("ui.appearance")))
            .then()
            .statusCode(200)
            .body("'ui.appearance'.theme", equalTo("dark"))
        api(user.token).delete(url(ApiPaths.mySetting("ui.appearance"))).then().statusCode(204)
        api(user.token).get(url(ApiPaths.MY_SETTINGS)).then().body("size()", equalTo(0))

        api(
            user.token,
        ).get(url(ApiPaths.MY_SESSIONS)).then().statusCode(200).body("find { it.current }.provider", equalTo("PLANNING_CENTER"))
        api(user.token).get(url(ApiPaths.USERS) + "?q=Instellingen").then().body("id", hasItem(user.id.toString()))

        // Only administrators manage accounts, and they can't lock themselves out.
        api(user.token).get(url(ApiPaths.USERS + "/accounts")).then().statusCode(403)
        val adminId =
            Uuid.parse(
                api(admin)
                    .get(url(ApiPaths.ME))
                    .then()
                    .extract()
                    .path("user.id"),
            )
        api(admin)
            .body("""{"isAdmin":false}""")
            .patch(url(ApiPaths.user(adminId)))
            .then()
            .statusCode(409)
        api(admin)
            .body("""{"isActive":false}""")
            .patch(url(ApiPaths.user(user.id)))
            .then()
            .statusCode(200)
        api(user.token).get(url(ApiPaths.ME)).then().statusCode(401)
        api(admin).get(url(ApiPaths.USERS)).then().body("id", org.hamcrest.Matchers.not(hasItem(user.id.toString())))
        api(admin).get(url(ApiPaths.USERS + "/accounts")).then().body("user.id", hasItem(user.id.toString()))
    }

    @Test
    fun `the Planning Center login endpoint exists`() {
        // Not configured in tests: the OIDC handshake is refused, but the route must exist.
        given()
            .redirects()
            .follow(false)
            .get(url(ApiPaths.AUTH_PLANNING_CENTER_LOGIN))
            .then()
            .statusCode(org.hamcrest.Matchers.not(404))
    }
}
