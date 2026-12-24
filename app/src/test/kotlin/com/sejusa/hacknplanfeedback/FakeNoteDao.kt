package com.sejusa.hacknplanfeedback

import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.NoteDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class FakeNoteDao : NoteDao {
    val notes = sortedMapOf<Long, Note>()

    override suspend fun get(id: Long) = notes[id]

    /** Tarda un poco, como Room: si fuera inmediata, los tests no verían los toques repetidos. */
    override suspend fun insert(note: Note): Long = withContext(Dispatchers.IO) {
        delay(20)
        val id = notes.size + 1L
        notes[id] = note.copy(id = id)
        id
    }

    override suspend fun update(note: Note) {
        notes.replace(note.id, note)
    }
    override suspend fun delete(note: Note) {
        notes -= note.id
    }
    override suspend fun deleteAll() = notes.clear()
}
