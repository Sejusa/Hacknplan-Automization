package com.sejusa.hacknplanfeedback

import android.app.Application
import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room.Room
import com.sejusa.hacknplanfeedback.data.HACKNPLAN_URL
import com.sejusa.hacknplanfeedback.data.KeyCipher
import com.sejusa.hacknplanfeedback.data.NoteDatabase
import com.sejusa.hacknplanfeedback.data.NoteRepository
import com.sejusa.hacknplanfeedback.data.ProjectRepository
import com.sejusa.hacknplanfeedback.data.SessionRepository
import com.sejusa.hacknplanfeedback.data.StyleRepository
import com.sejusa.hacknplanfeedback.data.createApi
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    val container by lazy { AppContainer(this) }
}

/**
 * Dependencias de la app. Todo se guarda en noBackupFilesDir, que Android nunca incluye en las copias de
 * seguridad ni al pasar los datos a otro móvil.
 */
class AppContainer(
    context: Context,
    baseUrl: String = HACKNPLAN_URL,
    private val dir: File = context.noBackupFilesDir,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun createStore(name: String) = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
    ) { File(dir, "$name.preferences_pb") }

    private val store = createStore("sesion")

    private val database =
        Room.databaseBuilder(context, NoteDatabase::class.java, File(dir, "notas.db").path).build()

    val sessions = SessionRepository(store, KeyCipher(), database.notes(), scope) { key -> createApi(key, baseUrl) }
    val projects = ProjectRepository(store)
    val notes = NoteRepository(database.notes())

    /** En su propio archivo: el de la sesión se vacía al cerrarla y el estilo tiene que quedarse. */
    val styles = StyleRepository(createStore("estilo"))
}
