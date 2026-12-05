package nl.komenzie.pms.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.komenzie.pms.app.data.ApiClient
import nl.komenzie.pms.app.data.AppGraph
import nl.komenzie.pms.app.data.Appearance
import nl.komenzie.pms.app.data.LocalGraph
import nl.komenzie.pms.app.designsystem.foundation.Surface
import nl.komenzie.pms.app.designsystem.theme.Motion
import nl.komenzie.pms.app.designsystem.theme.PmsTheme
import nl.komenzie.pms.app.platform.Platform
import nl.komenzie.pms.app.session.LoadingScreen
import nl.komenzie.pms.app.session.LoginScreen
import nl.komenzie.pms.app.session.ServerUnreachableScreen
import nl.komenzie.pms.app.session.SessionState
import nl.komenzie.pms.app.session.SessionViewModel
import nl.komenzie.pms.app.shell.AppShell

/** Root composable shared by every client platform. */
@Composable
fun App(platform: Platform) {
    val api = remember(platform) { ApiClient(platform.serverUrl) }
    val session = viewModel { SessionViewModel(api, platform) }
    val state by session.state.collectAsState()
    val appearance = remember(platform) { Appearance(platform) }

    PmsTheme(appearance.theme) {
        Surface(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state,
                contentKey = { (it as? SessionState.LoggedIn)?.me?.user?.id ?: it::class },
                transitionSpec = { fadeIn(Motion.normal()) togetherWith fadeOut(Motion.fast()) },
            ) { current ->
                when (current) {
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
                        // Everything the logged-in user works with lives as long as this branch.
                        val scope = rememberCoroutineScope()
                        val graph = remember { AppGraph(api, platform, appearance, current.me, scope) }
                        CompositionLocalProvider(LocalGraph provides graph) {
                            AppShell(onLogout = session::logout)
                        }
                    }
                }
            }
        }
    }
}
