package nl.komenzie.pms.attachment

import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.attachment.AttachmentDto

fun AttachmentEntity.toDto() =
    AttachmentDto(
        id = id.toShared(),
        fileName = fileName,
        contentType = contentType,
        sizeBytes = sizeBytes,
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        uploadedBy = uploadedBy?.toShared(),
        createdAt = createdAt.toShared(),
    )
