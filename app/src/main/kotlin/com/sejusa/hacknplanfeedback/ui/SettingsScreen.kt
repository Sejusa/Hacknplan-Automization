package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.data.User

@Composable
fun SettingsScreen(user: User, onLogout: () -> Unit) {
    var confirmingLogout by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Has entrado como", style = MaterialTheme.typography.labelLarge)
        Text(user.name.ifBlank { user.username }, style = MaterialTheme.typography.titleLarge)
        OutlinedButton({ confirmingLogout = true }) { Text("Cerrar sesión") }
    }

    if (confirmingLogout) {
        AlertDialog(
            onDismissRequest = { confirmingLogout = false },
            title = { Text("¿Cerrar sesión?") },
            text = { Text("Se borrarán de este móvil tu API key, tus borradores y los datos guardados.") },
            confirmButton = { TextButton(onLogout) { Text("Cerrar sesión") } },
            dismissButton = { TextButton({ confirmingLogout = false }) { Text("Cancelar") } },
        )
    }
}
