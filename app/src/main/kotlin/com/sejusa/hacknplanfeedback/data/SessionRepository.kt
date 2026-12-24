package com.sejusa.hacknplanfeedback.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    class LoggedIn(val user: User, val api: HacknPlanApi) : SessionState
}

private val API_KEY = stringPreferencesKey("api_key")
private val USER = stringPreferencesKey("user")

class SessionRepository(
    private val store: DataStore<Preferences>,
    private val cipher: KeyCipher,
    private val notes: NoteDao,
    scope: CoroutineScope,
    private val createApi: (key: String) -> HacknPlanApi,
) {
    val state: StateFlow<SessionState> = store.data
        .map { it[API_KEY] to it[USER] }
        .distinctUntilChanged()
        .map { (encryptedKey, user) ->
            val key = encryptedKey?.let(cipher::decrypt)
            if (key == null || user == null) SessionState.LoggedOut
            else SessionState.LoggedIn(json.decodeFromString(user), createApi(key))
        }
        .flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.Eagerly, SessionState.Loading)

    /** Valida la key contra HacknPlan y guarda la sesión cifrada. Si es otro usuario, borra todo lo del anterior. */
    suspend fun login(pastedKey: String) {
        val key = pastedKey.trim()
        if (key.isEmpty() || key.any { it !in '!'..'~' }) {
            throw UserError("Eso no parece una API key. Cópiala entera desde HacknPlan.")
        }
        val user = createApi(key).me()
        val encryptedKey = withContext(Dispatchers.IO) { cipher.encrypt(key) }
        val sameUser = store.data.first()[USER]?.let { json.decodeFromString<User>(it).id } == user.id
        if (!sameUser) notes.deleteAll()
        store.edit {
            if (!sameUser) it.clear()
            it[API_KEY] = encryptedKey
            it[USER] = json.encodeToString(user)
        }
    }

    /** Borra todo lo del usuario. No se puede cancelar a medias, aunque se cierre la pantalla. */
    suspend fun logout() = withContext(NonCancellable + Dispatchers.IO) {
        cipher.deleteKey()
        notes.deleteAll()
        store.edit { it.clear() }
        Unit
    }
}
