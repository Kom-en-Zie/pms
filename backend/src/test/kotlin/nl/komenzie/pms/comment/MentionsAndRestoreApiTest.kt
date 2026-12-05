package nl.komenzie.pms.comment

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.TestUser
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.id
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.comment.Mentions
import nl.komenzie.pms.unique
import nl.komenzie.pms.url
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

/** @-mentions, stage-change notifications and restoring deleted files. */
@QuarkusTest
class MentionsAndRestoreApiTest {
    private val admin by lazy { devLogin() }

    private fun member(
        space: Uuid,
        level: String,
        name: String = unique("Test Lid"),
    ): TestUser = regularUser(name).also { grant(admin, space, """{"type":"USER","userId":"${it.id}"}""", level) }

    private fun notificationTypes(user: TestUser): List<String> =
        api(user.token)
            .get(url(ApiPaths.MY_NOTIFICATIONS))
            .then()
            .statusCode(200)
            .extract()
            .path("type")

    private fun comment(
        token: String,
        task: Uuid,
        body: String,
    ): Uuid = api(token).body("""{"body":"$body"}""").post(url(ApiPaths.taskComments(task))).id()

    // --- Mentions ------------------------------------------------------------------------------

    @Test
    fun `mentioned people are notified once and start watching`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val anna = member(space, "COMMENT")
        val bram = member(space, "VIEW")
        // Bram already watches the task: he must get the mention, not also "comment added".
        api(bram.token).put(url(ApiPaths.taskWatcher(task, bram.id))).then().statusCode(200)

        comment(admin, task, "Kunnen ${Mentions.macro(anna.id, "Anna")} en ${Mentions.macro(bram.id, "Bram")} kijken?")

        assertTypes(listOf("comment.mentioned"), anna)
        assertTypes(listOf("comment.mentioned"), bram)
        api(admin).get(url(ApiPaths.task(task))).then().body("watcherIds", hasItem(anna.id.toString()))
    }

    @Test
    fun `people who can't see the task are not notified`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val outsider = regularUser()

        comment(admin, task, "Weet ${Mentions.macro(outsider.id, "Iemand")} dit?")

        assertTypes(emptyList(), outsider)
        api(admin).get(url(ApiPaths.task(task))).then().body("watcherIds", not(hasItem(outsider.id.toString())))
    }

    @Test
    fun `editing a comment only notifies newly mentioned people`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val anna = member(space, "VIEW")
        val bram = member(space, "VIEW")
        val id = comment(admin, task, "Vraag voor ${Mentions.macro(anna.id, "Anna")}")

        api(admin)
            .body("""{"body":"Vraag voor ${Mentions.macro(anna.id, "Anna")} en ${Mentions.macro(bram.id, "Bram")}"}""")
            .patch(url(ApiPaths.comment(id)))
            .then()
            .statusCode(200)

        assertTypes(listOf("comment.mentioned"), anna)
        assertTypes(listOf("comment.mentioned"), bram)
    }

    @Test
    fun `mentionable people are those who can see the task`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val name = unique("Zoekbaar")
        val member = member(space, "VIEW", name)
        val outsider = regularUser(unique("Zoekbaar"))

        api(member.token)
            .get(url(ApiPaths.taskMentionable(task)))
            .then()
            .statusCode(200)
            .body("id", hasItem(member.id.toString()))
            .body("id", not(hasItem(outsider.id.toString())))
        api(
            member.token,
        ).get(
            url(ApiPaths.taskMentionable(task)) + "?q=${name.substringAfter(' ')}",
        ).then()
            .body("id", equalTo(listOf(member.id.toString())))
    }

    // --- Stage changes -------------------------------------------------------------------------

    @Test
    fun `watchers hear about stage changes, unless they muted them`() {
        val space = newSpace(admin)
        val list = newList(admin, space)
        val task = newTask(admin, list)
        val anna = member(space, "VIEW")
        val bram = member(space, "VIEW")
        listOf(anna, bram).forEach { api(it.token).put(url(ApiPaths.taskWatcher(task, it.id))).then().statusCode(200) }
        api(bram.token)
            .body("""["task.stage_changed"]""")
            .put(url(ApiPaths.mySetting("notifications.muted_types")))
            .then()
            .statusCode(200)
        api(bram.token)
            .body("""["no.such.type"]""")
            .put(url(ApiPaths.mySetting("notifications.muted_types")))
            .then()
            .statusCode(400)

        val workflow =
            Uuid.parse(
                api(admin)
                    .get(url(ApiPaths.list(list)))
                    .then()
                    .extract()
                    .path("workflowId"),
            )
        val done =
            api(admin)
                .get(url(ApiPaths.workflow(workflow)))
                .then()
                .extract()
                .path<String>("stages.find { it.name == 'Klaar' }.id")
        api(admin)
            .body("""{"stageId":"$done"}""")
            .put(url(ApiPaths.taskStage(task)))
            .then()
            .statusCode(200)

        api(anna.token)
            .get(url(ApiPaths.MY_NOTIFICATIONS))
            .then()
            .body("find { it.type == 'task.stage_changed' }.data.stageName", equalTo("Klaar"))
            .body("find { it.type == 'task.stage_changed' }.data.category", equalTo("DONE"))
        assertTypes(emptyList(), bram)
        // The person who changed it isn't notified.
        api(
            admin,
        ).get(url(ApiPaths.MY_NOTIFICATIONS)).then().body("findAll { it.taskId == '$task' }.type", not(hasItem("task.stage_changed")))
    }

    // --- Restoring files -----------------------------------------------------------------------

    @Test
    fun `a deleted file comes back everywhere it was used`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val file =
            given()
                .cookie(SESSION_COOKIE, admin)
                .multiPart("file", "kabelschema.txt", "XLR".toByteArray(), "text/plain")
                .post(url(ApiPaths.taskAttachments(task)))
                .id()
        val commentId = comment(admin, task, "Zie link:attachment:$file[schema]")

        api(admin).delete(url(ApiPaths.attachment(file))).then().statusCode(204)
        api(admin).get(url(ApiPaths.taskAttachments(task))).then().body("$", hasSize<Any>(0))
        given()
            .cookie(SESSION_COOKIE, admin)
            .get(url(ApiPaths.attachmentContent(file)))
            .then()
            .statusCode(404)
        // Editing the comment while the file is deleted keeps the reference.
        api(
            admin,
        ).body("""{"body":"Zie link:attachment:$file[het schema]"}""").patch(url(ApiPaths.comment(commentId))).then().statusCode(200)
        api(admin)
            .get(url(ApiPaths.spaceDeletedAttachments(space)))
            .then()
            .body("attachment.id", equalTo(listOf(file.toString())))
            .body("[0].deletedBy", notNullValue())
            .body("[0].purgeAfter", notNullValue())

        api(admin)
            .post(url(ApiPaths.attachmentRestore(file)))
            .then()
            .statusCode(200)
            .body("fileName", equalTo("kabelschema.txt"))

        api(admin)
            .get(url(ApiPaths.taskAttachments(task)))
            .then()
            .body("attachment.id", equalTo(listOf(file.toString())))
            .body("[0].usages.source", containsInAnyOrder("UPLOAD", "COMMENT"))
        given()
            .cookie(SESSION_COOKIE, admin)
            .get(url(ApiPaths.attachmentContent(file)))
            .then()
            .statusCode(200)
        api(admin).get(url(ApiPaths.spaceDeletedAttachments(space))).then().body("$", hasSize<Any>(0))
    }

    @Test
    fun `only the uploader or a manager restores, and editors only see their own deleted files`() {
        val space = newSpace(admin)
        val uploader = member(space, "EDIT")
        val other = member(space, "EDIT")
        val file =
            given()
                .cookie(SESSION_COOKIE, uploader.token)
                .multiPart("file", "foto.txt", "x".toByteArray(), "text/plain")
                .post(url(ApiPaths.spaceAttachments(space)))
                .id()
        api(uploader.token).delete(url(ApiPaths.attachment(file))).then().statusCode(204)

        api(other.token).get(url(ApiPaths.spaceDeletedAttachments(space))).then().body("$", hasSize<Any>(0))
        api(other.token).post(url(ApiPaths.attachmentRestore(file))).then().statusCode(403)
        api(uploader.token).get(url(ApiPaths.spaceDeletedAttachments(space))).then().body("attachment.id", equalTo(listOf(file.toString())))
        api(uploader.token).post(url(ApiPaths.attachmentRestore(file))).then().statusCode(200)
        // Restoring again is harmless.
        api(uploader.token).post(url(ApiPaths.attachmentRestore(file))).then().statusCode(200)
    }

    private fun assertTypes(
        expected: List<String>,
        user: TestUser,
    ) = org.junit.jupiter.api.Assertions
        .assertEquals(expected, notificationTypes(user))
}
