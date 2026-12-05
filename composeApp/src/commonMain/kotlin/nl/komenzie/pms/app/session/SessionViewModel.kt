package nl.komenzie.pms.app.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.ApiClient
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.shared.api.ApiPaths

class SessionViewModel(
    private val api: ApiClient,
    private val platform: Platform,
) : ViewModel() {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state

    private val loginError = platform.startParameter("login_error").also { if (it != null) platform.clearStartParameters() }

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = SessionState.Loading
            _state.value =
                try {
                    api.me()?.let { SessionState.LoggedIn(it) } ?: SessionState.LoggedOut(api.authOptions(), loginError)
                } catch (_: Exception) {
                    SessionState.ServerUnreachable
                }
        }
    }

    /** Full-page navigation: the server redirects to Planning Center and back. */
    fun loginWithPlanningCenter() = platform.navigateTo(api.url(ApiPaths.AUTH_PLANNING_CENTER_LOGIN))

    fun loginAsDeveloper() {
        viewModelScope.launch {
            _state.value =
                try {
                    SessionState.LoggedIn(api.devLogin())
                } catch (_: Exception) {
                    SessionState.ServerUnreachable
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching { api.logout() }
            refresh()
        }
    }
}
