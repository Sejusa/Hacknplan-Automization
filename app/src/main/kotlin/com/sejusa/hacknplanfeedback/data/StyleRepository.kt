package com.sejusa.hacknplanfeedback.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Aspecto de la app. En el móvil se guarda el nombre de la constante: si se cambia, se vuelve al estilo inicial. */
enum class Style(val label: String) {
    Roninraver("Roninraver"),
    System("Sistema (colores del móvil)"),
}

private val STYLE = stringPreferencesKey("style")

class StyleRepository(private val store: DataStore<Preferences>) {
    val style: Flow<Style> = store.data
        .map { prefs -> Style.entries.find { it.name == prefs[STYLE] } ?: Style.Roninraver }
        .distinctUntilChanged()

    suspend fun select(style: Style) {
        store.edit { it[STYLE] = style.name }
    }
}
