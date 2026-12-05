package nl.komenzie.pms.task

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.AuditedEntity
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.shared.task.TaskPriority
import nl.komenzie.pms.shared.task.TaskRelationType
import org.hibernate.annotations.Generated
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.io.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity
@Table(name = "task")
class TaskEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<TaskEntity, UUID>

    @Id
    var id: UUID = newId()

    /** Assigned by the database sequence on insert. */
    @Generated
    @Column(insertable = false, updatable = false)
    var number: Long? = null
    lateinit var listId: UUID
    var parentTaskId: UUID? = null
    lateinit var stageId: UUID
    lateinit var title: String
    var description: String = ""

    @Enumerated(EnumType.STRING)
    var priority: TaskPriority? = null
    var startDate: LocalDate? = null
    var startTime: LocalTime? = null
    var dueDate: LocalDate? = null
    var dueTime: LocalTime? = null
    var position: Double = 0.0
    var recurrenceRule: String? = null
    var completedAt: Instant? = null
    var completedBy: UUID? = null
    var archivedAt: Instant? = null
}

@Embeddable
data class TaskUserId(
    var taskId: UUID? = null,
    var userId: UUID? = null,
) : Serializable

@Entity
@Table(name = "task_assignee")
class TaskAssigneeEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<TaskAssigneeEntity, TaskUserId>

    @EmbeddedId
    lateinit var id: TaskUserId
    var assignedAt: Instant = Instant.now()
}

@Entity
@Table(name = "task_watcher")
class TaskWatcherEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<TaskWatcherEntity, TaskUserId>

    @EmbeddedId
    lateinit var id: TaskUserId
    var createdAt: Instant = Instant.now()
}

@Entity
@Table(name = "task_relation")
class TaskRelationEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<TaskRelationEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var fromTaskId: UUID
    lateinit var toTaskId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var type: TaskRelationType
    var createdAt: Instant = Instant.now()
    var createdBy: UUID? = null
}

@Embeddable
data class TaskPropertyValueId(
    var taskId: UUID? = null,
    var propertyId: UUID? = null,
) : Serializable

@Entity
@Table(name = "task_property_value")
class TaskPropertyValueEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<TaskPropertyValueEntity, TaskPropertyValueId> {
        fun ofTask(taskId: UUID): List<TaskPropertyValueEntity> = list("id.taskId", taskId)
    }

    @EmbeddedId
    lateinit var id: TaskPropertyValueId

    /** Raw JSON of a `PropertyValue` from :shared (type-tagged). */
    @JdbcTypeCode(SqlTypes.JSON)
    lateinit var value: String
    var updatedAt: Instant = Instant.now()
    var updatedBy: UUID? = null
}
