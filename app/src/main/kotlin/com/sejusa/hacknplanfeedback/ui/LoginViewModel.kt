package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sejusa.hacknplanfeedback.data.SessionRepository
import com.sejusa.hacknplanfeedback.data.errorOf
import kotlinx.coroutines.launch

class LoginViewModel(private val sessions: SessionRepository) : ViewModel() {
    // Solo en memoria: con SavedState o rememberSaveable, Android escribiría la key en disco sin cifrar.
    var key by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    fun login() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            error = errorOf { sessions.login(key) }
            if (error == null) key = ""
            loading = false
        }
    }
}
