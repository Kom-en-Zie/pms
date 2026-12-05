package nl.komenzie.pms.comment

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.Table
import nl.komenzie.pms.task.TaskUserId
import java.time.Instant

/** Up to when someone has read a task's comments. */
@Entity
@Table(name = "task_comment_read")
class CommentReadEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<CommentReadEntity, TaskUserId>

    @EmbeddedId
    lateinit var id: TaskUserId
    lateinit var readUpTo: Instant
}
