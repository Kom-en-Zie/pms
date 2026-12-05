package nl.komenzie.pms.auth

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.devLogin
import nl.komenzie.pms.shared.api.ApiPaths
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.Test

@QuarkusTest
class AuthFlowTest {
    private val base = ApiPaths.BASE

    @Test
    fun `the login screen offers the development login in test mode`() {
        given()
            .get(base + ApiPaths.AUTH_OPTIONS)
            .then()
            .statusCode(200)
            .body("planningCenter", equalTo(false))
            .body("developmentLogin.username", equalTo("developer-admin"))
    }

    @Test
    fun `API calls without a session get 401, not a redirect`() {
        given()
            .redirects()
            .follow(false)
            .get(base + ApiPaths.ME)
            .then()
            .statusCode(401)
    }

    @Test
    fun `the development login creates an administrator session in a safe cookie`() {
        val setCookie =
            given()
                .post(base + ApiPaths.AUTH_DEV_LOGIN)
                .then()
                .statusCode(200)
                .body("user.displayName", equalTo("developer-admin"))
                .body("isAdmin", equalTo(true))
                .body("provider", equalTo("DEVELOPMENT"))
                .extract()
                .header("Set-Cookie")
        listOf("HttpOnly", "SameSite=Strict", "Path=/").forEach { assert(setCookie.contains(it, ignoreCase = true)) { setCookie } }
    }

    @Test
    fun `a session works until logout`() {
        val token = devLogin()

        given()
            .cookie(SESSION_COOKIE, token)
            .get(base + ApiPaths.ME)
            .then()
            .statusCode(200)
            .body("user.displayName", equalTo("developer-admin"))
            .body("email", nullValue())

        given()
            .cookie(SESSION_COOKIE, token)
            .post(base + ApiPaths.AUTH_LOGOUT)
            .then()
            .statusCode(204)
            .header("Set-Cookie", containsString("Max-Age=0"))

        given()
            .cookie(SESSION_COOKIE, token)
            .get(base + ApiPaths.ME)
            .then()
            .statusCode(401)
    }

    @Test
    fun `the session token also works as a bearer token`() {
        given()
            .header("Authorization", "Bearer ${devLogin()}")
            .get(base + ApiPaths.ME)
            .then()
            .statusCode(200)
    }

    @Test
    fun `an unknown token is rejected`() {
        given()
            .cookie(SESSION_COOKIE, "not-a-real-session")
            .get(base + ApiPaths.ME)
            .then()
            .statusCode(401)
    }
}
