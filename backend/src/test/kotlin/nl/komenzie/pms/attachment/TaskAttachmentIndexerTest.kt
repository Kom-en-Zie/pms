package nl.komenzie.pms.attachment

import io.quarkus.narayana.jta.QuarkusTransaction
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import nl.komenzie.pms.Fixtures
import nl.komenzie.pms.comment.CommentEntity
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.property.PropertyDefinitionEntity
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.attachment.AttachmentReferences
import nl.komenzie.pms.shared.attachment.AttachmentSource
import nl.komenzie.pms.shared.property.PropertyType
import nl.komenzie.pms.shared.property.PropertyValue
import nl.komenzie.pms.task.TaskEntity
import nl.komenzie.pms.task.TaskPropertyValueEntity
import nl.komenzie.pms.task.TaskPropertyValueId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

@QuarkusTest
class TaskAttachmentIndexerTest {
    @Inject
    lateinit var indexer: TaskAttachmentIndexer

    private fun attachment(spaceId: UUID): UUID =
        QuarkusTransaction.requiringNew().call {
            AttachmentEntity()
                .also {
                    it.spaceId = spaceId
                    it.fileName = "foto.jpg"
                    it.contentType = "image/jpeg"
                    it.sizeBytes = 1234
                    it.checksumSha256 = "0".repeat(64)
                    it.storageKey = UUID.randomUUID().toString()
                }.also { it.persist() }
                .id
        }

    private fun section(taskId: UUID): Set<Pair<UUID, AttachmentSource>> =
        QuarkusTransaction.requiringNew().call {
            TaskAttachmentEntity.ofTask(taskId).mapTo(HashSet()) { it.attachmentId to it.source }
        }

    @Test
    fun `every file a task points at shows up in its attachments section`() {
        val space = Fixtures.space()
        val inDescription = attachment(space)
        val inComment = attachment(space)
        val inProperty = attachment(space)
        val uploaded = attachment(space)
        val task = Fixtures.task(Fixtures.list(space), description = AttachmentReferences.imageMacro(inDescription.toShared(), "Mixer"))

        QuarkusTransaction.requiringNew().run {
            CommentEntity()
                .also {
                    it.taskId = task
                    it.body = "Offerte: ${AttachmentReferences.linkMacro(inComment.toShared(), "offerte.pdf")}"
                }.persist()
            val property =
                PropertyDefinitionEntity()
                    .also {
                        it.ownerSpaceId = space
                        it.name = "Bestanden"
                        it.type = PropertyType.ATTACHMENTS
                    }.also { it.persist() }
            TaskPropertyValueEntity()
                .also {
                    it.id = TaskPropertyValueId(task, property.id)
                    it.value = PmsJson.encodeToString(PropertyValue.serializer(), PropertyValue.Attachments(listOf(inProperty.toShared())))
                }.persist()
            indexer.addUpload(task, uploaded)
            indexer.reindex(task)
        }

        assertEquals(
            setOf(
                inDescription to AttachmentSource.DESCRIPTION,
                inComment to AttachmentSource.COMMENT,
                inProperty to AttachmentSource.PROPERTY,
                uploaded to AttachmentSource.UPLOAD,
            ),
            section(task),
        )
    }

    @Test
    fun `removing a reference removes it from the section, and unknown files are ignored`() {
        val space = Fixtures.space()
        val photo = attachment(space)
        val task =
            Fixtures.task(
                Fixtures.list(space),
                description =
                    AttachmentReferences.imageMacro(
                        photo.toShared(),
                    ) + "\n" + AttachmentReferences.imageMacro(UUID.randomUUID().toShared()),
            )
        QuarkusTransaction.requiringNew().run { indexer.reindex(task) }
        assertEquals(setOf(photo to AttachmentSource.DESCRIPTION), section(task))

        QuarkusTransaction.requiringNew().run {
            TaskEntity.findById(task)!!.description = "Opgelost, foto niet meer nodig."
            indexer.reindex(task)
        }
        assertEquals(emptySet<Pair<UUID, AttachmentSource>>(), section(task))
    }

    @Test
    fun `the JSON of property values is stored verbatim`() {
        val space = Fixtures.space()
        val task = Fixtures.task(Fixtures.list(space))
        val value = PropertyValue.RichText("*Let op:* niet ${AttachmentReferences.SCHEME}")
        val stored =
            QuarkusTransaction.requiringNew().call {
                val property =
                    PropertyDefinitionEntity()
                        .also {
                            it.ownerSpaceId = space
                            it.name = "Notitie"
                            it.type = PropertyType.RICH_TEXT
                            it.config = """{"maxLength":500}"""
                        }.also { it.persist() }
                TaskPropertyValueEntity()
                    .also {
                        it.id = TaskPropertyValueId(task, property.id)
                        it.value = PmsJson.encodeToString(PropertyValue.serializer(), value)
                    }.persist()
                property.id
            }

        QuarkusTransaction.requiringNew().run {
            val row = TaskPropertyValueEntity.findById(TaskPropertyValueId(task, stored))!!
            assertEquals(value, PmsJson.decodeFromString(PropertyValue.serializer(), row.value))
            assertEquals(
                """{"maxLength":500}""",
                PropertyDefinitionEntity
                    .findById(stored)!!
                    .toDto(emptyList())
                    .config
                    .toString(),
            )
        }
    }
}
