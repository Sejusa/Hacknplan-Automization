package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sejusa.hacknplanfeedback.data.Selection

@Composable
fun NoteScreen(
    viewModel: NoteViewModel,
    selection: Selection,
    snackbar: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    val titleFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { titleFocus.requestFocus() }

    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            NoteForm(viewModel, selection, titleFocus)
            // Aquí y no en el Scaffold: así se ve por encima del teclado y no tapa el botón de enviar.
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        if (viewModel.sending.isNotEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
        Button(
            onClick = {
                viewModel.send(selection)
                titleFocus.requestFocus()
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text("Enviar")
        }
    }
}

@Composable
private fun NoteForm(viewModel: NoteViewModel, selection: Selection, titleFocus: FocusRequester) {
    val data = selection.data
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        data.warnings.forEach { Warning(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Dropdown(
                label = "Tablero",
                options = data.boards,
                selected = selection.board,
                name = { it.name },
                onSelect = viewModel::selectBoard,
                isError = viewModel.showMissing && selection.board == null,
                modifier = Modifier.weight(1f),
            )
            if (data.categories.isNotEmpty()) {
                Dropdown(
                    label = "Categoría",
                    options = data.categories,
                    selected = selection.category,
                    name = { it.name },
                    onSelect = viewModel::selectCategory,
                    isError = viewModel.showMissing && selection.category == null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        OutlinedTextField(
            value = viewModel.title,
            onValueChange = { viewModel.title = it },
            modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            label = { Text("Título") },
            isError = viewModel.showMissing && viewModel.title.isBlank(),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            singleLine = true,
        )
        val descriptionRequired = data.project.moduleConfig.forceWorkItemDescription
        OutlinedTextField(
            value = viewModel.description,
            onValueChange = { viewModel.description = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (descriptionRequired) "Descripción" else "Descripción (opcional)") },
            isError = viewModel.showMissing && descriptionRequired && viewModel.description.isBlank(),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
            minLines = 2,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            data.reviewTag?.let { TagChip(it, selected = true, onClick = null) }
            data.tags.filter { it != data.reviewTag }.forEach { tag ->
                TagChip(tag, selected = tag.tagId in viewModel.tagIds) { viewModel.toggle(tag) }
            }
        }
        val pending by viewModel.pending.collectAsStateWithLifecycle()
        val drafts = pending.filter { it.id !in viewModel.sending }
        if (drafts.isNotEmpty()) DraftList(viewModel, drafts)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Dropdown(
    label: String,
    options: List<T>,
    selected: T?,
    name: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }, modifier) {
        OutlinedTextField(
            value = selected?.let(name) ?: "Elige",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            isError = isError,
            singleLine = true,
        )
        ExposedDropdownMenu(expanded, { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(name(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
