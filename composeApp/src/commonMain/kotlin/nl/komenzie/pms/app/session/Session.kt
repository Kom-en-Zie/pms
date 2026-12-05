package nl.komenzie.pms.app.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import nl.komenzie.pms.app.data.ApiClient
import nl.komenzie.pms.app.designsystem.AccentButton
import nl.komenzie.pms.app.designsystem.Brand
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.app.resources.Res
import nl.komenzie.pms.app.resources.action_retry
import nl.komenzie.pms.app.resources.app_name
import nl.komenzie.pms.app.resources.app_tagline
import nl.komenzie.pms.app.resources.error_server_unreachable
import nl.komenzie.pms.app.resources.loading
import nl.komenzie.pms.app.resources.login_developer
import nl.komenzie.pms.app.resources.login_developer_hint
import nl.komenzie.pms.app.resources.login_error_generic
import nl.komenzie.pms.app.resources.login_error_no_access
import nl.komenzie.pms.app.resources.login_error_wrong_organization
import nl.komenzie.pms.app.resources.login_planning_center
import nl.komenzie.pms.app.resources.login_unavailable
import nl.komenzie.pms.shared.api.ApiPaths
import nl.komenzie.pms.shared.auth.AuthOptionsDto
import nl.komenzie.pms.shared.user.MeDto
import org.jetbrains.compose.resources.stringResource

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

@Composable
fun LoginScreen(
    state: SessionState.LoggedOut,
    onPlanningCenter: () -> Unit,
    onDeveloper: () -> Unit,
) {
    CenteredColumn {
        BrandMark()
        Text(
            stringResource(Res.string.app_tagline),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        state.loginError?.let { code ->
            val message =
                when (code) {
                    "wrong_organization" -> Res.string.login_error_wrong_organization
                    "no_access" -> Res.string.login_error_no_access
                    else -> Res.string.login_error_generic
                }
            Text(stringResource(message), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
        if (state.options.planningCenter) {
            AccentButton(onClick = onPlanningCenter, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.login_planning_center))
            }
        }
        state.options.developmentLogin?.let { dev ->
            OutlinedButton(onClick = onDeveloper, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.login_developer, dev.username))
            }
            Text(stringResource(Res.string.login_developer_hint), style = MaterialTheme.typography.bodySmall)
        }
        if (!state.options.planningCenter && state.options.developmentLogin == null) {
            Text(stringResource(Res.string.login_unavailable), textAlign = TextAlign.Center)
        }
    }
}

/** The app name in the logo's gold-to-white gradient on a black disc, like the Kom en Zie logo. */
@Composable
private fun BrandMark() {
    Box(
        Modifier
            .size(112.dp)
            .clip(CircleShape)
            .background(Brand.Black)
            .border(1.dp, Brand.gradient, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(Res.string.app_name),
            style =
                MaterialTheme.typography.headlineLarge.copy(
                    brush = Brand.gradient,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                ),
        )
    }
}

@Composable
fun LoadingScreen() {
    CenteredColumn {
        CircularProgressIndicator()
        Text(stringResource(Res.string.loading))
    }
}

@Composable
fun ServerUnreachableScreen(onRetry: () -> Unit) {
    CenteredColumn {
        Text(stringResource(Res.string.error_server_unreachable), textAlign = TextAlign.Center)
        AccentButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(Res.string.action_retry)) }
    }
}

@Composable
private fun CenteredColumn(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().safeContentPadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { content() }
    }
}
