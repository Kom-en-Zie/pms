package nl.komenzie.pms.shared.user

import kotlinx.serialization.Serializable
import nl.komenzie.pms.shared.task.MyTaskDto

/** Someone as others see them (`GET /users/{id}`): the card and profile behind an @-mention. */
@Serializable
data class UserProfileDto(
    val user: UserDto,
    /** The teams and groups they are in, by name. */
    val teams: List<String> = emptyList(),
    /** Their open tasks, as far as the caller can see them; soonest due first. */
    val openTasks: List<MyTaskDto> = emptyList(),
)
