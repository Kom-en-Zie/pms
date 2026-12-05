package nl.komenzie.pms.shared.attachment

import nl.komenzie.pms.shared.property.PropertyValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AttachmentReferencesTest {
    private val photo = Uuid.parse("0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b")
    private val quote = Uuid.parse("0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8c")

    @Test
    fun `finds references in image and link macros`() {
        val text =
            """
            De mixer maakt een brom, zie:

            image::attachment:$photo[Foto van de mixer]

            Offerte: link:attachment:$quote[offerte.pdf] en nog eens link:attachment:$quote[dezelfde].
            """.trimIndent()

        assertEquals(setOf(photo, quote), AttachmentReferences.extract(text))
    }

    @Test
    fun `references are case insensitive and the macro helpers round trip`() {
        assertEquals(setOf(photo), AttachmentReferences.extract("attachment:${photo.toString().uppercase()}[x]"))
        assertEquals(setOf(photo), AttachmentReferences.extract(AttachmentReferences.imageMacro(photo, "alt")))
        assertEquals(setOf(quote), AttachmentReferences.extract(AttachmentReferences.linkMacro(quote, "pdf")))
    }

    @Test
    fun `ignores look-alikes`() {
        assertTrue(AttachmentReferences.extract("myattachment:$photo attachment:not-a-uuid attachment: $photo").isEmpty())
    }

    @Test
    fun `the task index collects every place a task uses a file`() {
        val upload = Uuid.random()
        val comment = Uuid.random()
        val property = Uuid.random()
        val files = Uuid.random()

        val index =
            TaskAttachmentIndex.compute(
                uploads = listOf(upload),
                description = AttachmentReferences.imageMacro(photo),
                comments = mapOf(comment to "Zie ${AttachmentReferences.linkMacro(quote, "offerte")}"),
                properties =
                    mapOf(
                        property to PropertyValue.RichText(AttachmentReferences.imageMacro(photo)),
                        files to PropertyValue.Attachments(listOf(quote)),
                        Uuid.random() to PropertyValue.Text("attachment:$photo is plain text here"),
                    ),
            )

        assertEquals(
            setOf(
                TaskAttachmentRef(upload, AttachmentUsage(AttachmentSource.UPLOAD)),
                TaskAttachmentRef(photo, AttachmentUsage(AttachmentSource.DESCRIPTION)),
                TaskAttachmentRef(quote, AttachmentUsage(AttachmentSource.COMMENT, commentId = comment)),
                TaskAttachmentRef(photo, AttachmentUsage(AttachmentSource.PROPERTY, propertyId = property)),
                TaskAttachmentRef(quote, AttachmentUsage(AttachmentSource.PROPERTY, propertyId = files)),
            ),
            index,
        )
    }
}
