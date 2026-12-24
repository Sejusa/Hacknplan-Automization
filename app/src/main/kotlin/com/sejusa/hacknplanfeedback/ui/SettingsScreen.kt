package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.Style

/** Ajustes. También es la primera pantalla tras entrar, mientras no hay proyecto elegido. */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    selection: Selection?,
    draftCount: Int,
    onChangeKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmingLogout by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadProjects() }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text("Has entrado como", style = MaterialTheme.typography.labelLarge)
            Text(viewModel.user.displayName, style = MaterialTheme.typography.titleLarge)
        }
        Text(
            if (selection == null) "Elige un proyecto" else "Proyecto",
            style = MaterialTheme.typography.titleMedium,
        )
        if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        ProjectList(viewModel, selection)
        selection?.data?.warnings?.forEach { Warning(it) }
        Text("Estilo", style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            Style.entries.forEach { style ->
                ChoiceRow(style.label, selected = style == LocalStyle.current) { viewModel.select(style) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onChangeKey, shape = buttonShape) { Text("Cambiar API key", style = choiceTextStyle) }
            OutlinedButton({ confirmingLogout = true }, shape = buttonShape) {
                Text("Cerrar sesión", style = choiceTextStyle)
            }
        }
    }

    if (confirmingLogout) {
        AlertDialog(
            onDismissRequest = { confirmingLogout = false },
            title = { Text("¿Cerrar sesión?") },
            text = {
                Text(
                    "Se borrarán de este móvil tu API key y los datos guardados." +
                        if (draftCount > 0) " También los borradores sin enviar: $draftCount." else "",
                )
            },
            confirmButton = { TextButton(viewModel::logout) { Text("Cerrar sesión") } },
            dismissButton = { TextButton({ confirmingLogout = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ProjectList(viewModel: SettingsViewModel, selection: Selection?) {
    viewModel.error?.let { error ->
        Warning(error)
        if (viewModel.openProjects == null) TextButton(viewModel::loadProjects) { Text("Reintentar") }
    }
    if (viewModel.openProjects?.isEmpty() == true) Text("No participas en ningún proyecto abierto de HacknPlan.")
    Column(Modifier.selectableGroup()) {
        viewModel.openProjects?.forEach { project ->
            ChoiceRow(
                project.name,
                selected = project.id == selection?.data?.project?.id,
                enabled = !viewModel.loading,
            ) { viewModel.select(project) }
        }
    }
}

@Composable
private fun ChoiceRow(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected, enabled, Role.RadioButton, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = null)
        ChoiceText(text, selected)
    }
}

@Composable
fun Warning(text: String) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Text(text, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
