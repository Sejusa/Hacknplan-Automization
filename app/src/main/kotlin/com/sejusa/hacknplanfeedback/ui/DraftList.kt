package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.ProjectData

/** Notas que no se han podido enviar. */
@Composable
fun DraftList(viewModel: NoteViewModel, drafts: List<Note>, data: ProjectData) {
    var deleting by remember { mutableStateOf<Note?>(null) }

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text("Borradores: ${drafts.size}", style = MaterialTheme.typography.titleMedium)
        TextButton(viewModel::retry, enabled = viewModel.sending.isEmpty()) { Text("Reintentar") }
    }
    drafts.forEach { note ->
        val sameProject = note.projectId == data.project.id
        val error = viewModel.errors[note.id]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 12.dp)) {
                Text(note.title, style = MaterialTheme.typography.bodyLarge)
                Text(
                    listOfNotNull(
                        note.workItemId?.let { "Ya es la tarea #$it. Solo falta moverla a Planned." },
                        error ?: "Sin enviar.".takeIf { note.workItemId == null },
                        "Es de otro proyecto: para corregirla, elígelo antes en Ajustes."
                            .takeIf { note.canBeEdited && !sameProject },
                    ).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(Modifier.align(Alignment.End)) {
                    if (note.canBeEdited && sameProject) {
                        TextButton({ viewModel.edit(note, data) }, enabled = viewModel.form.isEmpty) { Text("Corregir") }
                    }
                    TextButton({ deleting = note }) { Text("Borrar") }
                }
            }
        }
    }

    deleting?.let { note ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar el borrador?") },
            text = { Text("«${note.title}» se borrará de este móvil y no se podrá recuperar.") },
            confirmButton = {
                TextButton({
                    viewModel.delete(note)
                    deleting = null
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancelar") } },
        )
    }
}
