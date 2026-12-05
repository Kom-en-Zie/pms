package nl.komenzie.pms.user

import io.quarkus.test.junit.QuarkusTest
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.grant
import nl.komenzie.pms.id
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.regularUser
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.unique
import nl.komenzie.pms.url
import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

/** The card behind an @-mention: someone's teams and the open tasks of theirs you can see. */
@QuarkusTest
class UserProfileApiTest {
    private val admin by lazy { devLogin() }

    @Test
    fun `a profile shows teams and only the tasks the viewer can see`() {
        val shared = newSpace(admin)
        val hidden = newSpace(admin)
        val person = regularUser("Profiel Persoon")
        val viewer = regularUser().also { grant(admin, shared, """{"type":"USER","userId":"${it.id}"}""", "VIEW") }
        val visibleTask = newTask(admin, newList(admin, shared), title = "Camera klaarzetten")
        val hiddenTask = newTask(admin, newList(admin, hidden))
        listOf(visibleTask, hiddenTask).forEach {
            api(admin).put(url(ApiPaths.taskAssignee(it, person.id))).then().statusCode(200)
        }
        val camera = unique("Camera")
        val team = api(admin).body("""{"name":"$camera"}""").post(url(ApiPaths.DIRECTORY_GROUPS)).id()
        val old = api(admin).body("""{"name":"${unique("Oud")}"}""").post(url(ApiPaths.DIRECTORY_GROUPS)).id()
        listOf(team, old).forEach { api(admin).put(url(ApiPaths.directoryGroupMember(it, person.id))).then().statusCode(204) }
        api(admin)
            .body("""{"archived":true}""")
            .patch(url(ApiPaths.directoryGroup(old)))
            .then()
            .statusCode(200)

        api(viewer.token)
            .get(url(ApiPaths.user(person.id)))
            .then()
            .statusCode(200)
            .body("user.displayName", equalTo("Profiel Persoon"))
            .body("teams", contains(camera))
            .body("openTasks.task.id", contains(visibleTask.toString()))
            .body("openTasks[0].task.title", equalTo("Camera klaarzetten"))
    }

    @Test
    fun `an unknown person is not found`() {
        api(admin).get(url(ApiPaths.user(Uuid.random()))).then().statusCode(404)
    }
}
