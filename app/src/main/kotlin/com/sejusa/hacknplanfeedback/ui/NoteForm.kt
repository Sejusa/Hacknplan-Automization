package com.sejusa.hacknplanfeedback.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable

/**
 * La nota que se está escribiendo. Sobrevive si Android cierra la app, por ejemplo mientras se está jugando.
 *
 * Tiene que crearse en el ámbito de la actividad: Android no guarda el SavedState de los ViewModel de la sesión.
 */
@OptIn(SavedStateHandleSaveableApi::class)
class NoteForm(savedState: SavedStateHandle) : ViewModel() {
    var title by savedState.saveable { mutableStateOf("") }
    var description by savedState.saveable { mutableStateOf("") }
    var tagIds by savedState.saveable { mutableStateOf(emptySet<Int>()) }

    val isEmpty get() = title.isBlank() && description.isBlank()

    fun clear() {
        title = ""
        description = ""
        tagIds = emptySet()
    }
}
