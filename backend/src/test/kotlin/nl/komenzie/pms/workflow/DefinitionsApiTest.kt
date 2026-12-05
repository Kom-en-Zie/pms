package nl.komenzie.pms.workflow

import io.quarkus.test.junit.QuarkusTest
import nl.komenzie.pms.api
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.id
import nl.komenzie.pms.newList
import nl.komenzie.pms.newSpace
import nl.komenzie.pms.newTask
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.unique
import nl.komenzie.pms.url
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasItems
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import kotlin.uuid.Uuid

/** Workflows, stages, properties and options. */
@QuarkusTest
class DefinitionsApiTest {
    private val admin by lazy { devLogin() }

    private val repairStages =
        """[{"name":"Gemeld","category":"NOT_STARTED"},{"name":"Besteld","category":"IN_PROGRESS"},{"name":"Gerepareerd","category":"DONE"}]"""

    private fun newWorkflow(space: Uuid): Uuid =
        api(admin).body("""{"name":"${unique("Reparatie")}","stages":$repairStages}""").post(url(ApiPaths.spaceWorkflows(space))).id()

    private fun stageId(
        workflow: Uuid,
        name: String,
    ): Uuid =
        Uuid.parse(
            api(admin)
                .get(url(ApiPaths.workflow(workflow)))
                .then()
                .extract()
                .path("stages.find { it.name == '$name' }.id"),
        )

    @Test
    fun `workflows are available in their space and below`() {
        val media = newSpace(admin)
        val streaming = newSpace(admin, parent = media)
        val workflow = newWorkflow(media)

        api(admin)
            .get(url(ApiPaths.spaceWorkflows(streaming)))
            .then()
            .statusCode(200)
            .body("id", hasItems(workflow.toString(), "00000000-0000-7000-8000-000000000101"))
        api(admin).get(url(ApiPaths.spaceWorkflows(newSpace(admin)))).then().body("id", not(hasItem(workflow.toString())))
    }

    @Test
    fun `a workflow needs a start and a done stage`() {
        api(admin)
            .body("""{"name":"Half","stages":[{"name":"Open","category":"NOT_STARTED"}]}""")
            .post(url(ApiPaths.spaceWorkflows(newSpace(admin))))
            .then()
            .statusCode(400)
            .body("errors.code", hasItem("missing_done"))
    }

    @Test
    fun `stages can be added, moved, archived and deleted with a target`() {
        val space = newSpace(admin)
        val workflow = newWorkflow(space)
        val reported = stageId(workflow, "Gemeld")

        api(admin)
            .body("""{"name":"Wacht op onderdeel","category":"IN_PROGRESS","placement":{"type":"AFTER","id":"$reported"}}""")
            .post(url(ApiPaths.workflowStages(workflow)))
            .then()
            .statusCode(201)
            .body("stages.name", equalTo(listOf("Gemeld", "Wacht op onderdeel", "Besteld", "Gerepareerd")))

        val ordered = stageId(workflow, "Besteld")
        api(admin)
            .body("""{"placement":{"type":"START"}}""")
            .post(url(ApiPaths.workflowStageMove(workflow, ordered)))
            .then()
            .body("stages[0].name", equalTo("Besteld"))

        // A stage with tasks can't be archived, only deleted with a target.
        val list = newList(admin, space, extra = ""","workflowId":"$workflow"""")
        val task = newTask(admin, list, extra = ""","stageId":"$ordered"""")
        api(admin)
            .body("""{"archived":true}""")
            .patch(url(ApiPaths.workflowStage(workflow, ordered)))
            .then()
            .statusCode(409)
        api(admin).delete(url(ApiPaths.workflowStage(workflow, ordered))).then().statusCode(400)
        api(
            admin,
        ).delete(
            url(ApiPaths.workflowStage(workflow, ordered)) + "?moveTasksTo=$reported",
        ).then()
            .statusCode(200)
            .body("stages", hasSize<Any>(3))
        api(admin).get(url(ApiPaths.task(task))).then().body("stageId", equalTo(reported.toString()))

        // The last DONE stage can't go.
        api(admin).delete(url(ApiPaths.workflowStage(workflow, stageId(workflow, "Gerepareerd")))).then().statusCode(400)
    }

    @Test
    fun `a workflow in use can't be deleted`() {
        val space = newSpace(admin)
        val workflow = newWorkflow(space)
        val list = newList(admin, space, extra = ""","workflowId":"$workflow"""")

        api(admin)
            .delete(url(ApiPaths.workflow(workflow)))
            .then()
            .statusCode(409)
            .body("code", equalTo("workflow.in_use"))
        api(admin).delete(url(ApiPaths.list(list))).then().statusCode(204)
        api(admin).delete(url(ApiPaths.workflow(workflow))).then().statusCode(204)
    }

    @Test
    fun `properties apply to all lists or are opted into`() {
        val space = newSpace(admin)
        val location =
            api(
                admin,
            ).body(
                """{"name":"${unique("Locatie")}","type":"TEXT","appliesToAllLists":true}""",
            ).post(url(ApiPaths.spaceProperties(space)))
                .id()
        val serial =
            api(
                admin,
            ).body("""{"name":"${unique("Serienummer")}","type":"TEXT"}""").post(url(ApiPaths.spaceProperties(space))).id()
        val repairs = newList(admin, space)
        val other = newList(admin, space)

        api(admin)
            .body("""{"enabled":true,"required":true}""")
            .put(url(ApiPaths.listProperty(repairs, serial)))
            .then()
            .statusCode(200)

        api(
            admin,
        ).get(url(ApiPaths.listProperties(repairs))).then().body("definition.id", equalTo(listOf(location.toString(), serial.toString())))
        api(admin).get(url(ApiPaths.listProperties(other))).then().body("definition.id", equalTo(listOf(location.toString())))

        // A required property must be filled in on create.
        api(admin)
            .body("""{"title":"Zonder serienummer"}""")
            .post(url(ApiPaths.listTasks(repairs)))
            .then()
            .statusCode(400)
        newTask(admin, repairs, extra = ""","properties":{"$serial":{"type":"TEXT","text":"SN-001"}}""")
    }

    @Test
    fun `select values are validated and deleting an option clears it`() {
        val space = newSpace(admin)
        val property =
            api(admin)
                .body(
                    """{"name":"${unique(
                        "Kleur",
                    )}","type":"MULTI_SELECT","appliesToAllLists":true,"options":[{"label":"Rood"},{"label":"Blauw"}]}""",
                ).post(url(ApiPaths.spaceProperties(space)))
                .id()
        val options =
            api(admin)
                .get(url(ApiPaths.property(property)))
                .then()
                .extract()
                .path<List<String>>("options.id")
                .map(Uuid::parse)
        val task = newTask(admin, newList(admin, space))

        api(
            admin,
        ).body(
            """{"type":"MULTI_SELECT","optionIds":["${Uuid.random()}"]}""",
        ).put(url(ApiPaths.taskPropertyValue(task, property)))
            .then()
            .statusCode(400)
        api(admin)
            .body("""{"type":"TEXT","text":"rood"}""")
            .put(url(ApiPaths.taskPropertyValue(task, property)))
            .then()
            .statusCode(400)
        api(admin)
            .body("""{"type":"MULTI_SELECT","optionIds":["${options[0]}","${options[1]}"]}""")
            .put(url(ApiPaths.taskPropertyValue(task, property)))
            .then()
            .statusCode(200)
            .body("properties.'$property'.optionIds", hasSize<Any>(2))

        api(admin)
            .delete(url(ApiPaths.propertyOption(property, options[0])))
            .then()
            .statusCode(200)
            .body("options", hasSize<Any>(1))
        api(admin).get(url(ApiPaths.task(task))).then().body("properties.'$property'.optionIds", equalTo(listOf(options[1].toString())))
    }
}
