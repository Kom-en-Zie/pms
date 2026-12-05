package nl.komenzie.pms.view

import nl.komenzie.pms.common.persistence.asJsonObject
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.view.SavedViewDto

fun SavedViewEntity.toDto() =
    SavedViewDto(
        id = id.toShared(),
        spaceId = spaceId?.toShared(),
        listId = listId?.toShared(),
        ownerUserId = ownerUserId?.toShared(),
        name = name,
        type = type,
        config = config.asJsonObject(),
        position = position,
        version = version,
    )
