package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.SessionState
import com.sejusa.hacknplanfeedback.data.WorkItem
import com.sejusa.hacknplanfeedback.data.allWorkItems
import com.sejusa.hacknplanfeedback.data.errorOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch

class BoardViewModel(private val session: SessionState.LoggedIn) : ViewModel() {
    /** Tareas en Planned del tablero, de la más nueva a la más antigua. Null hasta que se descargan. */
    var tasks by mutableStateOf<List<WorkItem>?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var loadedBoard: Pair<Int, Int?>? = null
    private var job: Job? = null

    fun load(selection: Selection) {
        val projectId = selection.data.project.id
        val boardId = selection.board?.boardId
        val stageId = selection.data.plannedStage?.stageId
        if (loadedBoard != projectId to boardId) tasks = null
        loadedBoard = projectId to boardId

        // Al cambiar rápido de tablero, la respuesta del anterior no debe pisar a la del nuevo.
        job?.cancel()
        if (boardId == null || stageId == null) {
            tasks = null
            error = null
            loading = false
            return
        }
        loading = true
        job = viewModelScope.launch {
            error = errorOf { tasks = session.api.allWorkItems(projectId, boardId, stageId).toList() }
            loading = false
        }
    }
}
