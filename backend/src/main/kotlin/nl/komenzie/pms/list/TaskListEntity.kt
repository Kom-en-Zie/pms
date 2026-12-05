package nl.komenzie.pms.list

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.AuditedEntity
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.shared.list.TaskListKind
import nl.komenzie.pms.shared.list.TaskListStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** A section or project. Named TaskList because `List` is taken in Kotlin. */
@Entity
@Table(name = "task_list")
class TaskListEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<TaskListEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var spaceId: UUID

    @Enumerated(EnumType.STRING)
    lateinit var kind: TaskListKind
    lateinit var name: String
    var description: String = ""
    var color: String? = null
    var icon: String? = null
    lateinit var workflowId: UUID
    var position: Double = 0.0
    var startDate: LocalDate? = null
    var endDate: LocalDate? = null

    @Enumerated(EnumType.STRING)
    var status: TaskListStatus = TaskListStatus.ACTIVE
    var closedAt: Instant? = null
    var isTemplate: Boolean = false
    var templateId: UUID? = null
    var archivedAt: Instant? = null
}
