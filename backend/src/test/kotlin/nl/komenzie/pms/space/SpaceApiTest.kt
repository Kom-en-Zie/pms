package nl.komenzie.pms.space

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.junit.jupiter.api.Test
import java.util.UUID

@QuarkusTest
class SpaceApiTest {
    private val spaces = ApiPaths.BASE + ApiPaths.SPACES

    private fun create(
        token: String,
        parentId: Any,
        name: String,
    ) = given()
        .cookie(SESSION_COOKIE, token)
        .contentType(ContentType.JSON)
        .body("""{"parentId":"$parentId","name":"$name"}""")
        .post(spaces)

    @Test
    fun `an administrator sees the global space with MANAGE`() {
        given()
            .cookie(SESSION_COOKIE, devLogin())
            .get(spaces)
            .then()
            .statusCode(200)
            .body("find { it.kind == 'GLOBAL' }.id", equalTo(WellKnownIds.GLOBAL_SPACE.toString()))
            .body("find { it.kind == 'GLOBAL' }.myPermission", equalTo("MANAGE"))
    }

    @Test
    fun `spaces can be nested below other spaces`() {
        val token = devLogin()
        val media = "Media ${UUID.randomUUID()}"
        val mediaId =
            create(token, WellKnownIds.GLOBAL_SPACE, media)
                .then()
                .statusCode(201)
                .body("parentId", equalTo(WellKnownIds.GLOBAL_SPACE.toString()))
                .body("kind", equalTo("SPACE"))
                .extract()
                .path<String>("id")

        create(token, mediaId, "Streaming").then().statusCode(201).body("parentId", equalTo(mediaId))

        given()
            .cookie(SESSION_COOKIE, token)
            .get(spaces)
            .then()
            .statusCode(200)
            .body("name", hasItem(media))
            .body("name", hasItem("Streaming"))
    }

    @Test
    fun `the global space cannot be archived or deleted`() {
        val token = devLogin()
        val global = spaces + "/" + WellKnownIds.GLOBAL_SPACE
        given()
            .cookie(SESSION_COOKIE, token)
            .contentType(ContentType.JSON)
            .body("""{"archived":true}""")
            .patch(global)
            .then()
            .statusCode(400)
            .contentType("application/problem+json")
            .body("errors[0].field", equalTo("archived"))
            .body("errors[0].code", equalTo("global_space"))
        given()
            .cookie(SESSION_COOKIE, token)
            .delete(global)
            .then()
            .statusCode(409)
            .contentType("application/problem+json")
            .body("code", equalTo("space.global"))
        given()
            .cookie(SESSION_COOKIE, token)
            .get(spaces)
            .then()
            .statusCode(200)
            .body("find { it.kind == 'GLOBAL' }.archivedAt", equalTo(null))
    }

    @Test
    fun `sibling names are unique`() {
        val token = devLogin()
        val name = "Audio ${UUID.randomUUID()}"
        create(token, WellKnownIds.GLOBAL_SPACE, name).then().statusCode(201)
        create(token, WellKnownIds.GLOBAL_SPACE, name.uppercase())
            .then()
            .statusCode(409)
            .contentType("application/problem+json")
            .body("code", equalTo("space.name_taken"))
    }

    @Test
    fun `invalid input is answered with problem details`() {
        create(devLogin(), WellKnownIds.GLOBAL_SPACE, "  ")
            .then()
            .statusCode(400)
            .contentType("application/problem+json")
            .body("code", equalTo("validation_failed"))
            .body("errors[0].field", equalTo("name"))
            .body("errors[0].code", equalTo("required"))
    }

    @Test
    fun `an unknown parent is not found`() {
        create(devLogin(), UUID.randomUUID(), "Ergens").then().statusCode(404)
    }

    @Test
    fun `creating spaces requires a session`() {
        given()
            .contentType(ContentType.JSON)
            .body("""{"parentId":"${WellKnownIds.GLOBAL_SPACE}","name":"Anoniem"}""")
            .post(spaces)
            .then()
            .statusCode(401)
    }
}
