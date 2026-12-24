package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sejusa.hacknplanfeedback.AppContainer
import com.sejusa.hacknplanfeedback.data.SessionState

@Composable
fun AppContent(container: AppContainer) {
    val session by container.sessions.state.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize()) {
        when (val current = session) {
            SessionState.Loading -> {}
            SessionState.LoggedOut -> LoginScreen(viewModel { LoginViewModel(container.sessions) })
            is SessionState.LoggedIn -> key(current) {
                // Estos ViewModel duran lo que la sesión: al cerrarla no queda nada de ella en memoria.
                CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
                    MainScreen(container, current)
                }
            }
        }
    }
}

@Composable
private fun MainScreen(container: AppContainer, session: SessionState.LoggedIn) {
    val selection by container.projects.selection.collectAsStateWithLifecycle(null)
    SettingsScreen(
        viewModel { SettingsViewModel(session, container.sessions, container.projects) },
        selection,
        Modifier.safeDrawingPadding(),
    )
}
