package nl.komenzie.pms.user

import jakarta.enterprise.context.ApplicationScoped
import jakarta.transaction.Transactional
import nl.komenzie.pms.common.error.NotFoundProblem
import nl.komenzie.pms.common.security.Caller
import nl.komenzie.pms.directory.DirectoryGroupEntity
import nl.komenzie.pms.directory.DirectoryGroupMemberEntity
import nl.komenzie.pms.shared.directory.DirectoryGroupKind
import nl.komenzie.pms.shared.user.UserProfileDto
import nl.komenzie.pms.task.MyTasksService
import java.util.UUID

/** What anyone can see of a person: their teams, and those of their open tasks the viewer can see. */
@ApplicationScoped
class ProfileService(
    private val tasks: MyTasksService,
) {
    @Transactional
    fun profile(
        id: UUID,
        caller: Caller,
    ): UserProfileDto {
        val user = AppUserEntity.findById(id) ?: throw NotFoundProblem("user.not_found")
        val groupIds = DirectoryGroupMemberEntity.groupIdsOf(id)
        val teams =
            if (groupIds.isEmpty()) {
                emptyList()
            } else {
                DirectoryGroupEntity
                    .list("id in ?1 and archivedAt is null", groupIds)
                    .filter { it.kind in TEAM_KINDS }
                    .map { it.name }
                    .distinct()
                    .sortedBy { it.lowercase() }
            }
        return UserProfileDto(user.toDto(), teams, tasks.assignedTo(caller, includeCompleted = false, userId = id))
    }

    private companion object {
        /** Groups people recognise as a team; positions, lists and app permissions are too fine-grained. */
        val TEAM_KINDS = setOf(DirectoryGroupKind.SERVICES_TEAM, DirectoryGroupKind.GROUPS_GROUP, DirectoryGroupKind.CUSTOM)
    }
}
