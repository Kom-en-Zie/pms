package nl.komenzie.pms.task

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
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.notNullValue
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

/** Sections, projects and tasks. */
@QuarkusTest
class TaskApiTest {
    private val admin by lazy { devLogin() }

    private val repairStages =
        """[{"name":"Gemeld","category":"NOT_STARTED"},{"name":"Besteld","category":"IN_PROGRESS"},{"name":"Gerepareerd","category":"DONE"}]"""

    private fun stages(list: Uuid): Map<String, String> {
        val workflow =
            api(admin)
                .get(url(ApiPaths.list(list)))
                .then()
                .extract()
                .path<String>("workflowId")
        val response = api(admin).get(url(ApiPaths.workflow(Uuid.parse(workflow)))).then().extract()
        return response.path<List<String>>("stages.name").zip(response.path<List<String>>("stages.id")).toMap()
    }

    @Test
    fun `projects have periods and a status, sections don't`() {
        val space = newSpace(admin)
        val project = newList(admin, space, "PROJECT", ""","startDate":"2026-12-20","endDate":"2026-12-26"""")

        api(
            admin,
        ).body("""{"kind":"SECTION","name":"Fout","startDate":"2026-12-20"}""").post(url(ApiPaths.spaceLists(space))).then().statusCode(400)
        api(
            admin,
        ).body(
            """{"kind":"PROJECT","name":"Fout","startDate":"2026-12-20","endDate":"2026-12-01"}""",
        ).post(url(ApiPaths.spaceLists(space)))
            .then()
            .statusCode(400)
        api(
            admin,
        ).body(
            """{"kind":"SECTION","name":"Globaal"}""",
        ).post(url(ApiPaths.spaceLists(nl.komenzie.pms.shared.api.WellKnownIds.GLOBAL_SPACE)))
            .then()
            .statusCode(400)

        api(
            admin,
        ).body("""{"status":"COMPLETED"}""").patch(url(ApiPaths.list(project))).then().statusCode(200).body("closedAt", notNullValue())
        api(admin)
            .body("""{"status":"ACTIVE"}""")
            .patch(url(ApiPaths.list(project)))
            .then()
            .body("closedAt", nullValue())
        api(admin)
            .body("""{"status":"COMPLETED"}""")
            .patch(url(ApiPaths.list(newList(admin, space))))
            .then()
            .statusCode(400)
    }

    @Test
    fun `tasks start in the first stage and completing sets completedAt`() {
        val list = newList(admin, newSpace(admin))
        val stages = stages(list)
        val task = newTask(admin, list)

        api(admin)
            .get(url(ApiPaths.task(task)))
            .then()
            .body("stageId", equalTo(stages["Te doen"]))
            .body("number", notNullValue())
        api(admin)
            .body("""{"stageId":"${stages["Klaar"]}"}""")
            .put(url(ApiPaths.taskStage(task)))
            .then()
            .statusCode(200)
            .body("completedAt", notNullValue())
        api(admin)
            .body("""{"stageId":"${stages["Bezig"]}"}""")
            .put(url(ApiPaths.taskStage(task)))
            .then()
            .body("completedAt", nullValue())
        api(admin).get(url(ApiPaths.taskActivity(task))).then().body("type", hasItem("task.stage_changed"))
    }

    @Test
    fun `patching changes only what is sent`() {
        val task = newTask(admin, newList(admin, newSpace(admin)), extra = ""","priority":"HIGH","dueDate":"2026-12-24"""")

        api(admin)
            .body("""{"title":"Nieuwe titel","dueDate":{"value":null}}""")
            .patch(url(ApiPaths.task(task)))
            .then()
            .statusCode(200)
            .body("title", equalTo("Nieuwe titel"))
            .body("priority", equalTo("HIGH"))
            .body("dueDate", nullValue())
        api(admin)
            .body("""{"dueTime":{"value":"10:00:00"}}""")
            .patch(url(ApiPaths.task(task)))
            .then()
            .statusCode(400)
    }

    @Test
    fun `subtasks move along to another list and stages are remapped`() {
        val space = newSpace(admin)
        val from = newList(admin, space)
        val repairWorkflow =
            api(
                admin,
            ).body("""{"name":"${unique("Reparatie")}","stages":$repairStages}""").post(url(ApiPaths.spaceWorkflows(space))).id()
        val to = newList(admin, space, extra = ""","workflowId":"$repairWorkflow"""")
        val parent = newTask(admin, from)
        val child = newTask(admin, from, extra = ""","parentTaskId":"$parent"""")
        api(admin)
            .body("""{"stageId":"${stages(from)["Bezig"]}"}""")
            .put(url(ApiPaths.taskStage(child)))
            .then()
            .statusCode(200)

        api(
            admin,
        ).body("""{"listId":"$to"}""").post(url(ApiPaths.taskMove(parent))).then().statusCode(200).body("listId", equalTo(to.toString()))

        val toStages = stages(to)
        api(
            admin,
        ).get(
            url(ApiPaths.task(child)),
        ).then()
            .body(
                "listId",
                equalTo(to.toString()),
            ).body("parentTaskId", equalTo(parent.toString()))
            .body("stageId", equalTo(toStages["Besteld"]))
        api(admin)
            .get(url(ApiPaths.task(parent)))
            .then()
            .body("stageId", equalTo(toStages["Gemeld"]))
            .body("subtaskCount", equalTo(1))

        // A task can't become a subtask of its own subtask.
        api(admin)
            .body("""{"parentTaskId":{"value":"$child"}}""")
            .post(url(ApiPaths.taskMove(parent)))
            .then()
            .statusCode(400)
        // Make the child a top-level task.
        api(
            admin,
        ).body(
            """{"parentTaskId":{"value":null},"placement":{"type":"START"}}""",
        ).post(url(ApiPaths.taskMove(child)))
            .then()
            .statusCode(200)
            .body("parentTaskId", nullValue())
    }

    @Test
    fun `on a board a task moves to another stage and a place among its siblings in one go`() {
        val space = newSpace(admin)
        val list = newList(admin, space)
        val stages = stages(list)
        val (a, b, c) = List(3) { newTask(admin, list) }

        fun assertOrder(vararg tasks: Uuid) =
            api(admin).get(url(ApiPaths.listTasks(list))).then().body("id", contains(*tasks.map { it.toString() }.toTypedArray()))

        // Within its stage: c to the top.
        api(admin)
            .body("""{"placement":{"type":"BEFORE","id":"$a"}}""")
            .post(url(ApiPaths.taskMove(c)))
            .then()
            .statusCode(200)
        assertOrder(c, a, b)
        // To another stage, right after c.
        api(admin)
            .body("""{"stageId":"${stages["Bezig"]}","placement":{"type":"AFTER","id":"$c"}}""")
            .post(url(ApiPaths.taskMove(b)))
            .then()
            .statusCode(200)
            .body("stageId", equalTo(stages["Bezig"]))
        assertOrder(c, b, a)
        // Without a placement it keeps its place.
        api(admin)
            .body("""{"stageId":"${stages["Klaar"]}"}""")
            .post(url(ApiPaths.taskMove(a)))
            .then()
            .statusCode(200)
            .body("completedAt", notNullValue())
        assertOrder(c, b, a)
        // Only stages of the list's workflow.
        api(admin)
            .body("""{"stageId":"${Uuid.random()}"}""")
            .post(url(ApiPaths.taskMove(a)))
            .then()
            .statusCode(400)
        api(admin).get(url(ApiPaths.task(a))).then().body("stageId", equalTo(stages["Klaar"]))
    }

    @Test
    fun `changing a list's workflow remaps its tasks`() {
        val space = newSpace(admin)
        val list = newList(admin, space)
        val task = newTask(admin, list)
        api(admin)
            .body("""{"stageId":"${stages(list)["Klaar"]}"}""")
            .put(url(ApiPaths.taskStage(task)))
            .then()
            .statusCode(200)
        val repairWorkflow =
            api(
                admin,
            ).body("""{"name":"${unique("Reparatie")}","stages":$repairStages}""").post(url(ApiPaths.spaceWorkflows(space))).id()

        api(
            admin,
        ).body(
            """{"workflowId":"$repairWorkflow"}""",
        ).put(url(ApiPaths.listWorkflow(list)))
            .then()
            .statusCode(200)
            .body("workflowId", equalTo(repairWorkflow.toString()))
        api(
            admin,
        ).get(url(ApiPaths.task(task))).then().body("stageId", equalTo(stages(list)["Gerepareerd"])).body("completedAt", notNullValue())
    }

    @Test
    fun `projects can be created from a template`() {
        val space = newSpace(admin)
        val template = newList(admin, space, "PROJECT", ""","isTemplate":true""")
        val prepare = newTask(admin, template, "Draaiboek maken")
        newTask(admin, template, "Camera's klaarzetten", ""","parentTaskId":"$prepare"""")

        api(admin).get(url(ApiPaths.spaceLists(space))).then().body("id", not(hasItem(template.toString())))
        api(admin).get(url(ApiPaths.spaceLists(space)) + "?includeTemplates=true").then().body("id", hasItem(template.toString()))

        val christmas =
            api(admin)
                .body("""{"kind":"PROJECT","name":"Kerst 2026","templateId":"$template","startDate":"2026-12-24","endDate":"2026-12-26"}""")
                .post(url(ApiPaths.spaceLists(space)))
                .id()
        api(admin)
            .get(url(ApiPaths.listTasks(christmas)))
            .then()
            .body("title", containsInAnyOrder("Draaiboek maken", "Camera's klaarzetten"))
            .body("find { it.title == 'Camera\\'s klaarzetten' }.parentTaskId", notNullValue())
    }

    @Test
    fun `assigning notifies the assignee`() {
        val space = newSpace(admin)
        val user = regularUser("Test Cameraman")
        grant(admin, space, """{"type":"USER","userId":"${user.id}"}""", "EDIT")
        val task = newTask(admin, newList(admin, space), "Statief repareren")

        api(admin)
            .put(url(ApiPaths.taskAssignee(task, user.id)))
            .then()
            .statusCode(200)
            .body("assigneeIds", hasItem(user.id.toString()))
            .body("watcherIds", hasItem(user.id.toString()))
        api(user.token)
            .get(url(ApiPaths.MY_NOTIFICATIONS))
            .then()
            .statusCode(200)
            .body("find { it.type == 'task.assigned' }.data.title", equalTo("Statief repareren"))
        api(user.token).post(url(ApiPaths.MY_NOTIFICATIONS_READ_ALL)).then().statusCode(204)
        api(user.token).get(url(ApiPaths.MY_NOTIFICATIONS) + "?unreadOnly=true").then().body("$", hasSize<Any>(0))
    }

    @Test
    fun `my tasks lists what is assigned to me, open ones first`() {
        val space = newSpace(admin)
        val user = regularUser("Test Takenlijst")
        grant(admin, space, """{"type":"USER","userId":"${user.id}"}""", "EDIT")
        val list = newList(admin, space)
        val later = newTask(admin, list, "Later", ""","dueDate":"2027-01-10","assigneeIds":["${user.id}"]""")
        val soon = newTask(admin, list, "Eerst", ""","dueDate":"2026-12-10","assigneeIds":["${user.id}"]""")
        newTask(admin, list, "Niet van mij")
        api(user.token)
            .body("""{"stageId":"${stages(list)["Klaar"]}"}""")
            .put(url(ApiPaths.taskStage(later)))
            .then()
            .statusCode(200)

        api(
            user.token,
        ).get(
            url(ApiPaths.MY_TASKS),
        ).then()
            .statusCode(200)
            .body("task.title", equalTo(listOf("Eerst")))
            .body("[0].stage.name", equalTo("Te doen"))
        api(user.token)
            .get(url(ApiPaths.MY_TASKS) + "?includeCompleted=true")
            .then()
            .body("task.id", equalTo(listOf(soon.toString(), later.toString())))
            .body("[0].listName", notNullValue())
    }

    @Test
    fun `relations, lookup by number, archive and delete`() {
        val list = newList(admin, newSpace(admin))
        val a = newTask(admin, list)
        val b = newTask(admin, list)

        api(admin)
            .body("""{"toTaskId":"$b","type":"BLOCKS"}""")
            .post(url(ApiPaths.taskRelations(a)))
            .then()
            .statusCode(201)
        api(admin)
            .body("""{"toTaskId":"$b","type":"BLOCKS"}""")
            .post(url(ApiPaths.taskRelations(a)))
            .then()
            .statusCode(409)
        api(admin).get(url(ApiPaths.taskRelations(b))).then().body("type", equalTo(listOf("BLOCKS")))

        val number =
            api(admin)
                .get(url(ApiPaths.task(a)))
                .then()
                .extract()
                .path<Number>("number")
                .toLong()
        api(admin)
            .get(url(ApiPaths.taskByNumber(number)))
            .then()
            .statusCode(200)
            .body("id", equalTo(a.toString()))

        api(admin)
            .body("""{"archived":true}""")
            .patch(url(ApiPaths.task(a)))
            .then()
            .statusCode(200)
        api(admin).get(url(ApiPaths.listTasks(list))).then().body("id", equalTo(listOf(b.toString())))
        api(admin).delete(url(ApiPaths.task(b))).then().statusCode(204)
        api(admin).get(url(ApiPaths.task(b))).then().statusCode(404)
    }
}
