package nl.komenzie.pms.attachment

import io.quarkus.narayana.jta.QuarkusTransaction
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import jakarta.inject.Inject
import nl.komenzie.pms.SESSION_COOKIE
import nl.komenzie.pms.TestUser
import nl.komenzie.pms.api
import nl.komenzie.pms.common.persistence.toJava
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
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.nullValue
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.uuid.Uuid

@QuarkusTest
class PermanentDeleteApiTest {
    @Inject
    lateinit var storage: LocalAttachmentStorage

    @Inject
    lateinit var attachments: AttachmentTrashService

    private val admin by lazy { devLogin() }

    private fun member(
        space: Uuid,
        level: String,
    ): TestUser = regularUser(unique("Test Lid")).also { grant(admin, space, """{"type":"USER","userId":"${it.id}"}""", level) }

    private fun upload(
        token: String,
        path: String,
    ): Uuid =
        given()
            .cookie(SESSION_COOKIE, token)
            .multiPart("file", "persoonsgegevens.txt", "geheim".toByteArray(), "text/plain")
            .post(url(path))
            .id()

    private fun blobOf(file: Uuid): Path =
        QuarkusTransaction.requiringNew().call {
            storage.path(AttachmentEntity.findById(file.toJava())!!.storageKey)
        }

    @Test
    fun `the uploader removes a file for good, everywhere it was used`() {
        val space = newSpace(admin)
        val uploader = member(space, "EDIT")
        val list = newList(admin, space)
        val files =
            api(
                admin,
            ).body(
                """{"name":"${unique("Bestanden")}","type":"ATTACHMENTS","appliesToAllLists":true}""",
            ).post(url(ApiPaths.spaceProperties(space)))
                .id()
        val task = newTask(admin, list)
        val file = upload(uploader.token, ApiPaths.taskAttachments(task))
        val other = upload(uploader.token, ApiPaths.spaceAttachments(space))
        api(
            admin,
        ).body(
            """{"type":"ATTACHMENTS","attachmentIds":["$file","$other"]}""",
        ).put(url(ApiPaths.taskPropertyValue(task, files)))
            .then()
            .statusCode(200)
        api(admin)
            .body("""{"body":"Zie link:attachment:$file[bestand]"}""")
            .post(url(ApiPaths.taskComments(task)))
            .then()
            .statusCode(201)
        val blob = blobOf(file)
        assertTrue(Files.exists(blob))

        api(uploader.token).delete(url(ApiPaths.attachmentPermanently(file))).then().statusCode(204)

        assertFalse(Files.exists(blob), "The bytes are gone")
        api(admin).get(url(ApiPaths.attachment(file))).then().statusCode(404)
        api(admin).post(url(ApiPaths.attachmentRestore(file))).then().statusCode(404)
        api(admin).get(url(ApiPaths.spaceDeletedAttachments(space))).then().body("$", hasSize<Any>(0))
        // Only the other file is left in the property value and the attachments section.
        api(admin).get(url(ApiPaths.task(task))).then().body("properties.'$files'.attachmentIds", equalTo(listOf(other.toString())))
        api(admin).get(url(ApiPaths.taskAttachments(task))).then().body("attachment.id", equalTo(listOf(other.toString())))
        // The history says that a file was purged, not what it was called.
        api(admin)
            .get(url(ApiPaths.spaceActivity(space)))
            .then()
            .body("find { it.type == 'attachment.purged' }.data.attachmentId", equalTo(file.toString()))
            .body("find { it.type == 'attachment.purged' }.data.fileName", nullValue())
    }

    @Test
    fun `a manager can empty a deleted file from the restore list`() {
        val space = newSpace(admin)
        val uploader = member(space, "EDIT")
        val manager = member(space, "MANAGE")
        val file = upload(uploader.token, ApiPaths.spaceAttachments(space))
        api(uploader.token).delete(url(ApiPaths.attachment(file))).then().statusCode(204)

        api(manager.token).delete(url(ApiPaths.attachmentPermanently(file))).then().statusCode(204)

        api(manager.token).get(url(ApiPaths.spaceDeletedAttachments(space))).then().body("$", hasSize<Any>(0))
        assertFalse(QuarkusTransaction.requiringNew().call { AttachmentEntity.findById(file.toJava()) != null })
    }

    @Test
    fun `others can't delete a file permanently`() {
        val space = newSpace(admin)
        val uploader = member(space, "EDIT")
        val editor = member(space, "EDIT")
        val outsider = regularUser()
        val file = upload(uploader.token, ApiPaths.spaceAttachments(space))

        api(editor.token).delete(url(ApiPaths.attachmentPermanently(file))).then().statusCode(403)
        api(outsider.token).delete(url(ApiPaths.attachmentPermanently(file))).then().statusCode(404)
        api(uploader.token).get(url(ApiPaths.attachment(file))).then().statusCode(200)
        assertTrue(Files.exists(blobOf(file)))
    }

    @Test
    fun `housekeeping purges files deleted long enough ago`() {
        val space = newSpace(admin)
        val file = upload(admin, ApiPaths.spaceAttachments(space))
        val blob = blobOf(file)
        api(admin).delete(url(ApiPaths.attachment(file))).then().statusCode(204)

        // Pretend the retention period has passed.
        QuarkusTransaction.requiringNew().run { attachments.purgeDeletedBefore(Instant.now().plusSeconds(60)) }

        assertFalse(Files.exists(blob))
        api(
            admin,
        ).get(
            url(ApiPaths.spaceDeletedAttachments(space)),
        ).then()
            .body("attachment.id", org.hamcrest.Matchers.not(hasItem(file.toString())))
    }
}
