package com.sejusa.hacknplanfeedback.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Nota que aún no es una tarea en Planned. Se borra del móvil en cuanto lo es. */
@Entity
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Int,
    val boardId: Int,
    val categoryId: Int?,
    /** Las elegidas por el usuario. «Revisar» se añade al enviar. */
    val tagIds: List<Int>,
    val title: String,
    val description: String,
    /** Primer envío del que no se sabe si llegó a crear la tarea, en milisegundos. */
    val attemptedAt: Long? = null,
    /** Tarea ya creada: solo falta moverla a Planned. */
    val workItemId: Int? = null,
) {
    /** Solo si es seguro que no existe ya como tarea: corregirla entonces no puede duplicar nada. */
    val canBeEdited get() = attemptedAt == null && workItemId == null
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM Note ORDER BY id")
    fun all(): Flow<List<Note>>

    @Query("SELECT * FROM Note WHERE id = :id")
    suspend fun get(id: Long): Note?

    @Insert
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    @Query("DELETE FROM Note")
    suspend fun deleteAll()
}

class IdsConverter {
    @TypeConverter
    fun toText(ids: List<Int>): String = ids.joinToString(",")

    @TypeConverter
    fun toIds(text: String): List<Int> = text.split(",").filter { it.isNotEmpty() }.map { it.toInt() }
}

@Database(entities = [Note::class], version = 1, exportSchema = false)
@TypeConverters(IdsConverter::class)
abstract class NoteDatabase : RoomDatabase() {
    abstract fun notes(): NoteDao
}
