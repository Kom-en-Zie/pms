package nl.komenzie.pms.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.komenzie.pms.app.data.ApiClient
import nl.komenzie.pms.app.designsystem.PmsTheme
import nl.komenzie.pms.app.home.HomeScreen
import nl.komenzie.pms.app.home.HomeViewModel
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.app.session.LoadingScreen
import nl.komenzie.pms.app.session.LoginScreen
import nl.komenzie.pms.app.session.ServerUnreachableScreen
import nl.komenzie.pms.app.session.SessionState
import nl.komenzie.pms.app.session.SessionViewModel

/** Root composable shared by every client platform. */
@Composable
fun App(platform: Platform) {
    val api = remember(platform) { ApiClient(platform.serverUrl) }
    val session = viewModel { SessionViewModel(api, platform) }
    val state by session.state.collectAsState()

    PmsTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            when (val current = state) {
                SessionState.Loading -> {
                    LoadingScreen()
                }

                SessionState.ServerUnreachable -> {
                    ServerUnreachableScreen(onRetry = session::refresh)
                }

                is SessionState.LoggedOut -> {
                    LoginScreen(
                        state = current,
                        onPlanningCenter = session::loginWithPlanningCenter,
                        onDeveloper = session::loginAsDeveloper,
                    )
                }

                is SessionState.LoggedIn -> {
                    // A new view model (and live connection) per logged-in user.
                    key(current.me.user.id) {
                        val home =
                            viewModel(
                                key =
                                    current.me.user.id
                                        .toString(),
                            ) { HomeViewModel(api) }
                        HomeScreen(me = current.me, viewModel = home, onLogout = session::logout)
                    }
                }
            }
        }
    }
}
