package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sejusa.hacknplanfeedback.AppContainer
import com.sejusa.hacknplanfeedback.data.SessionState
import kotlinx.coroutines.launch

@Composable
fun AppContent(container: AppContainer) {
    val session by container.sessions.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    Surface(Modifier.fillMaxSize()) {
        when (val current = session) {
            SessionState.Loading -> {}
            SessionState.LoggedOut -> LoginScreen(viewModel { LoginViewModel(container.sessions) })
            is SessionState.LoggedIn ->
                SettingsScreen(current.user, onLogout = { scope.launch { container.sessions.logout() } })
        }
    }
}
