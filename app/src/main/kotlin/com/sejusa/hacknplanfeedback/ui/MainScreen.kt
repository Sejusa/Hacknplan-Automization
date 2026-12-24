package com.sejusa.hacknplanfeedback.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sejusa.hacknplanfeedback.AppContainer
import com.sejusa.hacknplanfeedback.R
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.SessionState

private enum class Tab(val label: String, @param:DrawableRes val icon: Int) {
    Note("Nueva nota", R.drawable.ic_note),
    Board("Tablero", R.drawable.ic_board),
    Settings("Ajustes", R.drawable.ic_settings),
}

@Composable
fun MainScreen(container: AppContainer, session: SessionState.LoggedIn) {
    // Hasta leer del disco no se sabe si hay proyecto: sin esto parpadearía la pantalla de elegirlo.
    var loaded by remember { mutableStateOf(false) }
    val selection by produceState<Selection?>(null) {
        container.projects.selection.collect {
            value = it
            loaded = true
        }
    }
    if (!loaded) return

    var tab by rememberSaveable { mutableStateOf(Tab.Note) }
    BackHandler(tab != Tab.Note) { tab = Tab.Note }

    val noteViewModel = viewModel {
        NoteViewModel(session, container.projects, container.notes, createSavedStateHandle())
    }
    LifecycleStartEffect(Unit) {
        noteViewModel.refreshProject()
        onStopOrDispose {}
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(noteViewModel.message) {
        noteViewModel.message?.let {
            snackbar.showSnackbar(it)
            noteViewModel.message = null
        }
    }

    Scaffold(
        snackbarHost = { if (tab != Tab.Note) SnackbarHost(snackbar) },
        bottomBar = {
            if (selection != null) {
                NavigationBar {
                    Tab.entries.forEach {
                        NavigationBarItem(
                            selected = tab == it,
                            onClick = { tab = it },
                            icon = { Icon(painterResource(it.icon), null) },
                            label = { Text(it.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
        val current = selection
        when {
            current == null || tab == Tab.Settings -> SettingsScreen(
                viewModel { SettingsViewModel(session, container.sessions, container.projects) },
                current,
                modifier,
            )
            tab == Tab.Board ->
                BoardScreen(viewModel { BoardViewModel(session) }, current, noteViewModel::selectBoard, modifier)
            else -> NoteScreen(noteViewModel, current, snackbar, modifier)
        }
    }
}
