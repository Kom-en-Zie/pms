package nl.komenzie.pms.comment

import io.quarkus.test.junit.QuarkusTest
import io.restassured.response.Response
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.url
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.uuid.Uuid

/** Up to when someone has read a task's comments: the unread dot on its conversation. */
@QuarkusTest
class CommentReadApiTest {
    private val admin by lazy { devLogin() }

    private fun readUpTo(
        token: String,
        task: Uuid,
    ): String? =
        api(token)
            .get(url(ApiPaths.taskCommentsRead(task)))
            .then()
            .statusCode(200)
            .extract()
            .path("readUpTo")

    private fun markRead(
        token: String,
        task: Uuid,
        upTo: String?,
    ): Response = api(token).body(if (upTo == null) "{}" else """{"readUpTo":"$upTo"}""").put(url(ApiPaths.taskCommentsRead(task)))

    @Test
    fun `the marker starts empty, is personal and only moves forward`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))
        val viewer = regularUser().also { grant(admin, space, """{"type":"USER","userId":"${it.id}"}""", "VIEW") }
        api(admin)
            .body("""{"body":"Wie neemt de camera mee?"}""")
            .post(url(ApiPaths.taskComments(task)))
            .then()
            .statusCode(201)
        // As stored, so it compares exactly with the marker.
        val createdAt: String =
            api(admin)
                .get(url(ApiPaths.taskComments(task)))
                .then()
                .extract()
                .path("[0].createdAt")

        assertNull(readUpTo(viewer.token, task))

        markRead(viewer.token, task, createdAt).then().statusCode(200).body("readUpTo", equalTo(createdAt))
        markRead(viewer.token, task, "2000-01-01T00:00:00Z").then().statusCode(200).body("readUpTo", equalTo(createdAt))
        assertEquals(createdAt, readUpTo(viewer.token, task))
        assertNull(readUpTo(admin, task))
    }

    @Test
    fun `the marker never moves past now`() {
        val space = newSpace(admin)
        val task = newTask(admin, newList(admin, space))

        val future: String =
            markRead(admin, task, "2999-01-01T00:00:00Z")
                .then()
                .statusCode(200)
                .extract()
                .path("readUpTo")
        assertTrue(Instant.parse(future) <= Instant.now())

        val now: String =
            markRead(admin, task, null)
                .then()
                .statusCode(200)
                .extract()
                .path("readUpTo")
        assertTrue(Instant.parse(now) >= Instant.parse(future))
    }

    @Test
    fun `people who can't see the task can't read or mark it`() {
        val task = newTask(admin, newList(admin, newSpace(admin)))
        val outsider = regularUser()

        api(outsider.token).get(url(ApiPaths.taskCommentsRead(task))).then().statusCode(404)
        markRead(outsider.token, task, null).then().statusCode(404)
    }
}
