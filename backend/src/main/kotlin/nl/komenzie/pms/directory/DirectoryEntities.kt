package nl.komenzie.pms.directory

import io.quarkus.hibernate.orm.panache.kotlin.PanacheCompanionBase
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import nl.komenzie.pms.common.persistence.newId
import nl.komenzie.pms.common.persistence.toShared
import nl.komenzie.pms.shared.directory.DirectoryGroupDto
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.directory.DirectoryProvider
import java.io.Serializable
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "directory_group")
class DirectoryGroupEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<DirectoryGroupEntity, UUID> {
        fun findExternal(
            provider: DirectoryProvider,
            kind: DirectoryGroupKind,
            externalId: String,
        ): DirectoryGroupEntity? = find("provider = ?1 and kind = ?2 and externalId = ?3", provider, kind, externalId).firstResult()
    }

    @Id
    var id: UUID = newId()

    @Enumerated(EnumType.STRING)
    lateinit var provider: DirectoryProvider

    @Enumerated(EnumType.STRING)
    lateinit var kind: DirectoryGroupKind
    var externalId: String? = null
    var parentId: UUID? = null
    lateinit var name: String
    var syncedAt: Instant? = null
    var archivedAt: Instant? = null
    var createdAt: Instant = Instant.now()
    var updatedAt: Instant = Instant.now()

    fun toDto() =
        DirectoryGroupDto(
            id = id.toShared(),
            provider = provider,
            kind = kind,
            name = name,
            externalId = externalId,
            parentId = parentId?.toShared(),
            syncedAt = syncedAt?.let { kotlin.time.Instant.fromEpochMilliseconds(it.toEpochMilli()) },
        )
}

@Embeddable
data class DirectoryGroupMemberId(
    var groupId: UUID? = null,
    var userId: UUID? = null,
) : Serializable

@Entity
@Table(name = "directory_group_member")
class DirectoryGroupMemberEntity : PanacheEntityBase {
    companion object : PanacheCompanionBase<DirectoryGroupMemberEntity, DirectoryGroupMemberId> {
        fun groupIdsOf(userId: UUID): Set<UUID> = list("id.userId", userId).mapTo(HashSet()) { it.id.groupId!! }
    }

    @EmbeddedId
    lateinit var id: DirectoryGroupMemberId
    var syncedAt: Instant = Instant.now()
}
