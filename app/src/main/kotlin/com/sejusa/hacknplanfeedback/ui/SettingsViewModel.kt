package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sejusa.hacknplanfeedback.data.Project
import com.sejusa.hacknplanfeedback.data.ProjectRepository
import com.sejusa.hacknplanfeedback.data.SessionRepository
import com.sejusa.hacknplanfeedback.data.SessionState
import com.sejusa.hacknplanfeedback.data.Style
import com.sejusa.hacknplanfeedback.data.StyleRepository
import com.sejusa.hacknplanfeedback.data.errorOf
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val session: SessionState.LoggedIn,
    private val sessions: SessionRepository,
    private val projects: ProjectRepository,
    private val styles: StyleRepository,
) : ViewModel() {
    val user = session.user

    /** Null hasta que se descargan. */
    var openProjects by mutableStateOf<List<Project>?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun loadProjects() = whileLoading {
        openProjects = session.api.projects().filter { it.closingDate == null }.sortedBy { it.name.lowercase() }
    }

    fun select(project: Project) = whileLoading { projects.select(session.api, project.id) }

    fun select(style: Style) {
        viewModelScope.launch { styles.select(style) }
    }

    fun logout() {
        viewModelScope.launch { sessions.logout() }
    }

    private fun whileLoading(block: suspend () -> Unit) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            error = errorOf(block)
            loading = false
        }
    }
}
