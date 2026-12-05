package nl.komenzie.pms.space

import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.directory.DirectoryGroupEntity
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.Principal
import nl.komenzie.pms.shared.access.PrincipalType
import nl.komenzie.pms.shared.access.SpaceGrantDto
import nl.komenzie.pms.shared.space.SpaceDto
import nl.komenzie.pms.user.AppUserEntity

fun SpaceEntity.toDto(myPermission: PermissionLevel?) =
    SpaceDto(
        id = id.toShared(),
        parentId = parentId?.toShared(),
        kind = kind,
        name = name,
        description = description,
        color = color,
        icon = icon,
        position = position,
        archivedAt = archivedAt?.toShared(),
        version = version,
        myPermission = myPermission,
    )

fun SpaceGrantEntity.toDto(
    user: AppUserEntity?,
    group: DirectoryGroupEntity?,
) = SpaceGrantDto(
    id = id.toShared(),
    spaceId = spaceId.toShared(),
    principal =
        when (principalType) {
            PrincipalType.USER -> Principal.User(userId!!.toShared())
            PrincipalType.GROUP -> Principal.Group(groupId!!.toShared())
            PrincipalType.ALL_USERS -> Principal.AllUsers
        },
    level = level,
    createdAt = createdAt.toShared(),
    user = user?.toDto(),
    group = group?.toDto(),
)
