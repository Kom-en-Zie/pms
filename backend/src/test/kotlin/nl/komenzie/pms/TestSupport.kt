package nl.komenzie.pms

import io.quarkus.arc.Arc
import io.quarkus.narayana.jta.QuarkusTransaction
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import io.restassured.response.Response
import io.restassured.specification.RequestSpecification
import nl.komenzie.pms.common.security.SessionService
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.api.WellKnownIds
import nl.komenzie.pms.shared.auth.AuthProvider
import nl.komenzie.pms.user.AppUserEntity
import java.util.UUID
import kotlin.uuid.Uuid

const val SESSION_COOKIE = "pms_session"

/** Logs in through the development login (a system administrator) and returns the session token. */
fun devLogin(): String =
    given()
        .post(ApiPaths.BASE + ApiPaths.AUTH_DEV_LOGIN)
        .then()
        .statusCode(200)
        .extract()
        .cookie(SESSION_COOKIE)

/** A regular (non-admin) user with a session. */
data class TestUser(
    val id: Uuid,
    val token: String,
)

fun regularUser(name: String = "Test Vrijwilliger"): TestUser {
    val userId = QuarkusTransaction.requiringNew().call { AppUserEntity().also { it.displayName = name }.also { it.persist() }.id }
    val token =
        Arc
            .container()
            .instance(SessionService::class.java)
            .get()
            .create(userId, AuthProvider.PLANNING_CENTER, "test")
            .token
    return TestUser(Uuid.parse(userId.toString()), token)
}

fun url(path: String) = ApiPaths.BASE + path

/** A JSON request as the given session. */
fun api(token: String): RequestSpecification = given().cookie(SESSION_COOKIE, token).contentType(ContentType.JSON)

fun Response.id(expectedStatus: Int = 201): Uuid = Uuid.parse(then().statusCode(expectedStatus).extract().path<String>("id"))

fun unique(prefix: String) = "$prefix ${UUID.randomUUID().toString().take(8)}"

fun newSpace(
    token: String,
    parent: Uuid = WellKnownIds.GLOBAL_SPACE,
    name: String = unique("Space"),
): Uuid = api(token).body("""{"parentId":"$parent","name":"$name"}""").post(url(ApiPaths.SPACES)).id()

fun newList(
    token: String,
    space: Uuid,
    kind: String = "SECTION",
    extra: String = "",
): Uuid = api(token).body("""{"kind":"$kind","name":"${unique("Lijst")}"$extra}""").post(url(ApiPaths.spaceLists(space))).id()

fun newTask(
    token: String,
    list: Uuid,
    title: String = unique("Taak"),
    extra: String = "",
): Uuid = api(token).body("""{"title":"$title"$extra}""").post(url(ApiPaths.listTasks(list))).id()

fun grant(
    admin: String,
    space: Uuid,
    principal: String,
    level: String,
) = api(admin)
    .body("""{"principal":$principal,"level":"$level"}""")
    .post(url(ApiPaths.spaceGrants(space)))
    .then()
    .statusCode(201)
