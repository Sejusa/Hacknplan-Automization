package com.sejusa.hacknplanfeedback

import com.sejusa.hacknplanfeedback.data.Note
import com.sejusa.hacknplanfeedback.data.NoteDao

class FakeNoteDao : NoteDao {
    val notes = sortedMapOf<Long, Note>()

    override suspend fun get(id: Long) = notes[id]
    override suspend fun insert(note: Note): Long {
        val id = notes.size + 1L
        notes[id] = note.copy(id = id)
        return id
    }
    override suspend fun update(note: Note) {
        notes.replace(note.id, note)
    }
    override suspend fun delete(note: Note) {
        notes -= note.id
    }
    override suspend fun deleteAll() = notes.clear()
}
