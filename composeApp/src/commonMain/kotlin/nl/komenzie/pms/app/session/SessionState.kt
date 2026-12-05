package nl.komenzie.pms.app.session

import nl.komenzie.pms.shared.auth.AuthOptionsDto
import nl.komenzie.pms.shared.user.MeDto

sealed interface SessionState {
    data object Loading : SessionState

    data object ServerUnreachable : SessionState

    data class LoggedOut(
        val options: AuthOptionsDto,
        /** Error code from a failed Planning Center login (`?login_error=`). */
        val loginError: String?,
    ) : SessionState

    data class LoggedIn(
        val me: MeDto,
    ) : SessionState
}
