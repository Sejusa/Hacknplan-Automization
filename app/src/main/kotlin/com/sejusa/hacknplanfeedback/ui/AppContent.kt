package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sejusa.hacknplanfeedback.AppContainer
import com.sejusa.hacknplanfeedback.data.SessionState

@Composable
fun AppContent(container: AppContainer) {
    val form = viewModel { NoteForm(createSavedStateHandle()) }
    val session by container.sessions.state.collectAsStateWithLifecycle()
    val style by container.styles.style.collectAsStateWithLifecycle(null)

    // Hasta leer el estilo del disco no se pinta nada: si no, el inicial parpadearía antes que el elegido.
    AppTheme(style ?: return) {
        Surface(Modifier.fillMaxSize()) {
            when (val current = session) {
                SessionState.Loading -> {}
                SessionState.LoggedOut -> {
                    LaunchedEffect(Unit) { form.clear() }
                    LoginScreen(viewModel { LoginViewModel(container.sessions) })
                }
                is SessionState.LoggedIn -> key(current.id) {
                    // Estos ViewModel duran lo que la sesión: al cerrarla no queda nada de ella en memoria.
                    CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
                        MainScreen(container, current, form)
                    }
                }
            }
        }
    }
}
