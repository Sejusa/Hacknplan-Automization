package com.sejusa.hacknplanfeedback

import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.NoteDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

class FakeNoteDao : NoteDao {
    private val table = MutableStateFlow(emptyMap<Long, Note>())
    val notes get() = table.value

    override fun all() = table.map { it.values.sortedBy(Note::id) }
    override suspend fun get(id: Long) = notes[id]

    /** Tarda un poco, como Room: si fuera inmediata, los tests no verían los toques repetidos. */
    override suspend fun insert(note: Note): Long = withContext(Dispatchers.IO) {
        delay(20)
        val id = (notes.keys.maxOrNull() ?: 0) + 1
        table.update { it + (id to note.copy(id = id)) }
        id
    }

    override suspend fun update(note: Note) = table.update { if (note.id in it) it + (note.id to note) else it }
    override suspend fun delete(note: Note) = table.update { it - note.id }
    override suspend fun deleteAll() = table.update { emptyMap() }
}
