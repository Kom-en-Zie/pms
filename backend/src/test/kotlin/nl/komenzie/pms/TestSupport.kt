package nl.komenzie.pms

import io.restassured.RestAssured.given
import nl.komenzie.pms.shared.api.ApiPaths

const val SESSION_COOKIE = "pms_session"

/** Logs in through the development login and returns the session token. */
fun devLogin(): String =
    given()
        .post(ApiPaths.BASE + ApiPaths.AUTH_DEV_LOGIN)
        .then()
        .statusCode(200)
        .extract()
        .cookie(SESSION_COOKIE)
