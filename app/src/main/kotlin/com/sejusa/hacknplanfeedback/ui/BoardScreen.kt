package com.sejusa.hacknplanfeedback.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sejusa.hacknplanfeedback.data.Board
import com.sejusa.hacknplanfeedback.data.Selection
import com.sejusa.hacknplanfeedback.data.WorkItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoardScreen(
    viewModel: BoardViewModel,
    selection: Selection,
    onSelectBoard: (Board) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Se recarga cada vez que se abre la pestaña, para que aparezcan las notas recién enviadas.
    LaunchedEffect(selection.data.project.id, selection.board?.boardId) { viewModel.load(selection) }

    Column(modifier.fillMaxSize()) {
        Dropdown(
            label = "Tablero",
            options = selection.data.boards,
            selected = selection.board,
            name = { it.name },
            onSelect = onSelectBoard,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        PullToRefreshBox(viewModel.loading, onRefresh = { viewModel.load(selection) }) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val problems = listOfNotNull(viewModel.error) +
                    if (selection.board == null || selection.data.plannedStage == null) selection.data.warnings else emptyList()
                items(problems) { Warning(it) }
                viewModel.tasks?.let { tasks ->
                    item {
                        Text(
                            if (tasks.isEmpty()) "No hay tareas en Planned." else "En Planned: ${tasks.size}",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    items(tasks, key = { it.workItemId }) { TaskCard(it) }
                }
            }
        }
    }
}

@Composable
private fun TaskCard(task: WorkItem) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                listOfNotNull("#${task.workItemId}", task.category?.name).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(task.title, style = MaterialTheme.typography.bodyLarge)
            if (task.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    task.tags.forEach { TagLabel(it) }
                }
            }
        }
    }
}
