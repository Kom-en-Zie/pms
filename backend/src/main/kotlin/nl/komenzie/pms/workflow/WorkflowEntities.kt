package nl.komenzie.pms.workflow

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import nl.komenzie.pms.common.persistence.AuditedEntity
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.workflow.StageCategory
import nl.komenzie.pms.shared.workflow.StageDto
import nl.komenzie.pms.shared.workflow.WorkflowDto
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "workflow")
class WorkflowEntity : AuditedEntity() {
    companion object : PanacheCompanionBase<WorkflowEntity, UUID>

    @Id
    var id: UUID = newId()
    lateinit var ownerSpaceId: UUID
    lateinit var name: String
    var description: String = ""
    var position: Double = 0.0
    var archivedAt: Instant? = null

    fun toDto(stages: List<StageEntity>) =
        WorkflowDto(
            id = id.toShared(),
            ownerSpaceId = ownerSpaceId.toShared(),
            name = name,
            description = description,
            stages = stages.filter { it.archivedAt == null }.sortedBy { it.position }.map { it.toDto() },
            version = version,
        )
}

@Entity
@Table(name = "stage")
class StageEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<StageEntity, UUID> {
        fun ofWorkflow(workflowId: UUID): List<StageEntity> = list("workflowId = ?1 order by position", workflowId)
    }

    @Id
    var id: UUID = newId()
    lateinit var workflowId: UUID
    lateinit var name: String

    @Enumerated(EnumType.STRING)
    lateinit var category: StageCategory
    var color: String? = null
    var position: Double = 0.0
    var archivedAt: Instant? = null
    var createdAt: Instant = Instant.now()
    var updatedAt: Instant = Instant.now()

    @Version
    var version: Long = 0

    fun toDto() = StageDto(id = id.toShared(), name = name, category = category, color = color, position = position)
}
