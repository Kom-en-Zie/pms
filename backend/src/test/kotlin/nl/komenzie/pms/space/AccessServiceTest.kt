package nl.komenzie.pms.space

import io.quarkus.narayana.jta.QuarkusTransaction
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import nl.komenzie.pms.Fixtures
import nl.komenzie.pms.auth.ExternalGroup
import nl.komenzie.pms.directory.DirectoryGroupMemberEntity
import nl.komenzie.pms.directory.DirectorySyncService
import nl.komenzie.pms.shared.access.PermissionLevel
import nl.komenzie.pms.shared.access.PrincipalType
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.user.AppUserEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.UUID

@QuarkusTest
class AccessServiceTest {
    @Inject
    lateinit var access: AccessService

    @Inject
    lateinit var directory: DirectorySyncService

    private fun user(): UUID =
        QuarkusTransaction.requiringNew().call {
            AppUserEntity().also { it.displayName = "Test Vrijwilliger" }.also { it.persist() }.id
        }

    private fun team(id: String) = ExternalGroup(DirectoryGroupKind.SERVICES_TEAM, id, "Team $id")

    private fun grant(
        spaceId: UUID,
        level: PermissionLevel,
        userId: UUID? = null,
        groupId: UUID? = null,
    ) = QuarkusTransaction.requiringNew().run {
        SpaceGrantEntity()
            .also {
                it.spaceId = spaceId
                it.principalType = if (userId != null) PrincipalType.USER else PrincipalType.GROUP
                it.userId = userId
                it.groupId = groupId
                it.level = level
            }.persist()
    }

    @Test
    fun `access via a Planning Center team is inherited and can only be raised below`() {
        val volunteer = user()
        val teamId = "team-${UUID.randomUUID()}"
        directory.syncMemberships(volunteer, mapOf(DirectoryGroupKind.SERVICES_TEAM to listOf(team(teamId))))
        val group = QuarkusTransaction.requiringNew().call { DirectoryGroupMemberEntity.groupIdsOf(volunteer).single() }

        val media = Fixtures.space()
        val streaming = Fixtures.space(parentId = media)
        val other = Fixtures.space()
        grant(media, PermissionLevel.EDIT, groupId = group)
        grant(streaming, PermissionLevel.VIEW, userId = volunteer)
        grant(streaming, PermissionLevel.MANAGE, groupId = group)
        access.invalidate()

        val levels = access.levels(access.subjectOf(volunteer, isAdmin = false))
        assertEquals(PermissionLevel.EDIT, levels[media])
        assertEquals(PermissionLevel.MANAGE, levels[streaming])
        assertNull(levels[other])
    }

    @Test
    fun `a new sync replaces memberships of the synced kinds only`() {
        val volunteer = user()
        val a = "team-${UUID.randomUUID()}"
        val b = "team-${UUID.randomUUID()}"
        val group = ExternalGroup(DirectoryGroupKind.GROUPS_GROUP, "group-${UUID.randomUUID()}", "Techniek")
        directory.syncMemberships(
            volunteer,
            mapOf(DirectoryGroupKind.SERVICES_TEAM to listOf(team(a), team(b)), DirectoryGroupKind.GROUPS_GROUP to listOf(group)),
        )
        // Groups could not be fetched this time: they stay; team b was left.
        directory.syncMemberships(volunteer, mapOf(DirectoryGroupKind.SERVICES_TEAM to listOf(team(a))))

        val names =
            QuarkusTransaction.requiringNew().call {
                DirectoryGroupMemberEntity
                    .groupIdsOf(volunteer)
                    .map {
                        nl.komenzie.pms.directory.DirectoryGroupEntity
                            .findById(it)!!
                            .name
                    }.toSet()
            }
        assertEquals(setOf("Team $a", "Techniek"), names)
    }
}
