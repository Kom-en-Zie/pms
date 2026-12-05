package nl.komenzie.pms.comment

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import nl.komenzie.pms.common.persistence.newId
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "comment")
class CommentEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<CommentEntity, UUID> {
        fun ofTask(taskId: UUID): List<CommentEntity> = list("taskId = ?1 order by createdAt", taskId)
    }

    @Id
    var id: UUID = newId()
    lateinit var taskId: UUID
    var parentCommentId: UUID? = null
    var authorId: UUID? = null

    /** AsciiDoc. */
    lateinit var body: String
    var createdAt: Instant = Instant.now()
    var editedAt: Instant? = null
    var deletedAt: Instant? = null

    @Version
    var version: Long = 0
}
