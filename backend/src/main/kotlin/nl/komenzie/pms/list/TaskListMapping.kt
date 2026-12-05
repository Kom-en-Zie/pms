package nl.komenzie.pms.list

import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.property.ListPropertyEntity
import nl.komenzie.pms.shared.list.TaskListDto

fun TaskListEntity.toDto() =
    TaskListDto(
        id = id.toShared(),
        spaceId = spaceId.toShared(),
        kind = kind,
        name = name,
        description = description,
        color = color,
        icon = icon,
        workflowId = workflowId.toShared(),
        position = position,
        startDate = startDate?.toShared(),
        endDate = endDate?.toShared(),
        status = status,
        closedAt = closedAt?.toShared(),
        isTemplate = isTemplate,
        templateId = templateId?.toShared(),
        properties = ListPropertyEntity.list("id.listId", id).map { it.toDto() },
        archivedAt = archivedAt?.toShared(),
        version = version,
    )
